# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

AgroSense API — a RESTful backend for an agricultural IoT platform. ESP32 devices post sensor readings and receive actuation commands; a React web app consumes the same API. The project is in **early skeleton state** (only `AgroSenseServerApplication.java` exists); the full implementation spec lives in `PROMPT_AgroSense_API_v2.md`.

## Stack

- Java 21, Spring Boot 3.x (target from spec — current `pom.xml` bootstrapped with 4.0.5, align to spec when implementing)
- Spring Web MVC, Spring Data JPA, Spring Security
- PostgreSQL 15+ with JSONB columns (`@JdbcTypeCode(SqlTypes.JSON)`)
- Flyway 10+ for migrations (`src/main/resources/db/migration/V{n}__*.sql`)
- JJWT 0.12.3 for JWT auth
- MapStruct 1.5.5.Final + Lombok (annotation processors must be declared in `maven-compiler-plugin`)
- SpringDoc OpenAPI / Swagger UI at `/swagger-ui.html`

## Commands

```bash
# Build (skip tests)
./mvnw clean package -DskipTests

# Run locally (requires PostgreSQL)
./mvnw spring-boot:run

# Run all tests
./mvnw test

# Run a single test class
./mvnw test -Dtest=AuthServiceImplTest

# Start PostgreSQL via Docker (from docker-compose.yml)
docker compose up db -d

# Start full stack
docker compose up --build
```

## Architecture (Clean Architecture by package)

```
br.com.cardosofiles.agro_sense_server   ← root package (current skeleton)
com.agrosense.api                        ← target package per spec
├── config/          SecurityConfig, SwaggerConfig, JwtConfig
├── domain/entity/   User, Project, Device, Measurement, InstitutionalDomain
├── application/
│   ├── dto/request/ RegisterRequestDTO, LoginRequestDTO, ManifestRequestDTO, ...
│   ├── dto/response/LoginResponseDTO, DeviceResponseDTO, MeasurementResponseDTO, ...
│   ├── service/     AuthService, HardwareService, ProjectService, DeviceService (interfaces)
│   ├── service/impl/ *ServiceImpl (return DTOs via MapStruct, never entities)
│   └── mapper/      ProjectMapper, DeviceMapper, MeasurementMapper (MapStruct)
├── infrastructure/
│   ├── repository/  Spring Data JPA repositories
│   ├── security/    JwtService, JwtAuthFilter, ApiTokenAuthFilter, UserDetailsServiceImpl
│   └── exception/   GlobalExceptionHandler (@RestControllerAdvice), ErrorResponseDTO
└── web/controller/  AuthController, HardwareController, ProjectController, DeviceController
```

## Key Design Rules

- **Two auth mechanisms**: JWT (Bearer token) for web clients; `X-Agro-Token` API token for ESP32 hardware endpoints (`/api/v1/hw/**`).
- **`newConfig` flag**: `Device.configUpdatedAt.isAfter(Device.lastDataAt)` — tells ESP32 to fetch updated actuator config.
- **JSONB fields** (`manifest`, `config`, `data`): use `@JdbcTypeCode(SqlTypes.JSON)` + `@Column(columnDefinition = "jsonb")` with `Map<String, Object>`.
- **Controllers**: zero business logic — delegate entirely to Service.
- **Services**: always return DTOs (never entities). Validate ownership with `resource.getOwner().getId().equals(currentUser.getId())`, throw `AccessDeniedException` on failure.
- **Jackson**: configured with `SNAKE_CASE` — do not use `@JsonProperty` on Records.
- **DTOs**: Java Records with Jakarta Validation annotations (`@NotBlank`, `@Email`, `@Size`).
- **MapStruct + Lombok**: both annotation processors must be listed in `maven-compiler-plugin` `<annotationProcessorPaths>` with `-Amapstruct.defaultComponentModel=spring`.
- **Flyway migrations** run in order V1–V5: users → institutional_domains → projects → devices → measurements.

## Environment Variables

| Variable | Default |
|---|---|
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/agrosense` |
| `DATABASE_USER` | `agrosense` |
| `DATABASE_PASS` | `agrosense` |
| `JWT_SECRET` | (must be ≥256-bit string) |

---

# context-mode — MANDATORY routing rules

You have context-mode MCP tools available. These rules are NOT optional — they protect your context window from flooding. A single unrouted command can dump 56 KB into context and waste the entire session.

## BLOCKED commands — do NOT attempt these

### curl / wget — BLOCKED
Any Bash command containing `curl` or `wget` is intercepted and replaced with an error message. Do NOT retry.
Instead use:
- `ctx_fetch_and_index(url, source)` to fetch and index web pages
- `ctx_execute(language: "javascript", code: "const r = await fetch(...)")` to run HTTP calls in sandbox

### Inline HTTP — BLOCKED
Any Bash command containing `fetch('http`, `requests.get(`, `requests.post(`, `http.get(`, or `http.request(` is intercepted and replaced with an error message. Do NOT retry with Bash.
Instead use:
- `ctx_execute(language, code)` to run HTTP calls in sandbox — only stdout enters context

### WebFetch — BLOCKED
WebFetch calls are denied entirely. The URL is extracted and you are told to use `ctx_fetch_and_index` instead.
Instead use:
- `ctx_fetch_and_index(url, source)` then `ctx_search(queries)` to query the indexed content

## REDIRECTED tools — use sandbox equivalents

### Bash (>20 lines output)
Bash is ONLY for: `git`, `mkdir`, `rm`, `mv`, `cd`, `ls`, `npm install`, `pip install`, and other short-output commands.
For everything else, use:
- `ctx_batch_execute(commands, queries)` — run multiple commands + search in ONE call
- `ctx_execute(language: "shell", code: "...")` — run in sandbox, only stdout enters context

### Read (for analysis)
If you are reading a file to **Edit** it → Read is correct (Edit needs content in context).
If you are reading to **analyze, explore, or summarize** → use `ctx_execute_file(path, language, code)` instead. Only your printed summary enters context. The raw file content stays in the sandbox.

### Grep (large results)
Grep results can flood context. Use `ctx_execute(language: "shell", code: "grep ...")` to run searches in sandbox. Only your printed summary enters context.

## Tool selection hierarchy

1. **GATHER**: `ctx_batch_execute(commands, queries)` — Primary tool. Runs all commands, auto-indexes output, returns search results. ONE call replaces 30+ individual calls.
2. **FOLLOW-UP**: `ctx_search(queries: ["q1", "q2", ...])` — Query indexed content. Pass ALL questions as array in ONE call.
3. **PROCESSING**: `ctx_execute(language, code)` | `ctx_execute_file(path, language, code)` — Sandbox execution. Only stdout enters context.
4. **WEB**: `ctx_fetch_and_index(url, source)` then `ctx_search(queries)` — Fetch, chunk, index, query. Raw HTML never enters context.
5. **INDEX**: `ctx_index(content, source)` — Store content in FTS5 knowledge base for later search.

## Subagent routing

When spawning subagents (Agent/Task tool), the routing block is automatically injected into their prompt. Bash-type subagents are upgraded to general-purpose so they have access to MCP tools. You do NOT need to manually instruct subagents about context-mode.

## Output constraints

- Keep responses under 500 words.
- Write artifacts (code, configs, PRDs) to FILES — never return them as inline text. Return only: file path + 1-line description.
- When indexing content, use descriptive source labels so others can `ctx_search(source: "label")` later.

## ctx commands

| Command | Action |
|---------|--------|
| `ctx stats` | Call the `ctx_stats` MCP tool and display the full output verbatim |
| `ctx doctor` | Call the `ctx_doctor` MCP tool, run the returned shell command, display as checklist |
| `ctx upgrade` | Call the `ctx_upgrade` MCP tool, run the returned shell command, display as checklist |
