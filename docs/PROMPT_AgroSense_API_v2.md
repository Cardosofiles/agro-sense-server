# PROMPT — AgroSense API (Java 21 + Spring Boot 3.x)

# Para uso no Claude Sonnet 4.6

# Versão: 2.0 (Corrigida e Atualizada)

---

Você é um Engenheiro de Software Sênior especialista em Java 21 e Spring Boot 3.x.
Sua tarefa é implementar do zero a **AgroSense API** — uma API RESTful para uma
plataforma IoT agrícola que recebe dados de dispositivos embarcados ESP32 e serve
informações para uma Plataforma Web em React.

---

## 🎯 OBJETIVO

Gere o código-fonte completo e funcional do projeto Spring Boot, seguindo
Clean Architecture, com todos os arquivos organizados por pacote.
Gere arquivo por arquivo, de forma completa, sem omitir nenhuma linha de código.

---

## 🛠️ STACK OBRIGATÓRIA

- Java 21 (LTS)
- Spring Boot 3.x (versão mais recente estável)
- Spring Web (Spring MVC)
- Spring Data JPA
- Spring Security
- PostgreSQL 15+ com suporte a JSONB nativo
- JJWT (io.jsonwebtoken 0.12.3) para JWT
- Flyway 10+ para migrations (com flyway-database-postgresql)
- MapStruct 1.5.5.Final para mapeamento DTO ↔ Entity
- Lombok (para entidades JPA — getters, setters, builders)
- Jakarta Validation (@NotNull, @NotBlank, @Size, @Email)
- SpringDoc OpenAPI 3 + Swagger UI (springdoc-openapi-starter-webmvc-ui 2.5.0)
- Docker + docker-compose.yml + Dockerfile

---

## 📁 ESTRUTURA DE PACOTES (Clean Architecture)

```
com.agrosense.api
├── config/
│   ├── SecurityConfig.java
│   ├── SwaggerConfig.java
│   └── JwtConfig.java
├── domain/
│   └── entity/
│       ├── User.java
│       ├── Project.java
│       ├── Device.java
│       ├── Measurement.java
│       └── InstitutionalDomain.java
├── application/
│   ├── dto/
│   │   ├── request/
│   │   │   ├── RegisterRequestDTO.java
│   │   │   ├── LoginRequestDTO.java
│   │   │   ├── ManifestRequestDTO.java
│   │   │   ├── HardwareDataRequestDTO.java
│   │   │   ├── ProjectRequestDTO.java
│   │   │   ├── DevicePatchDTO.java
│   │   │   └── CommandRequestDTO.java
│   │   └── response/
│   │       ├── LoginResponseDTO.java
│   │       ├── RegisterResponseDTO.java
│   │       ├── ConfigDTO.java
│   │       ├── HardwareDataResponseDTO.java
│   │       ├── ProjectResponseDTO.java
│   │       ├── DeviceResponseDTO.java
│   │       └── MeasurementResponseDTO.java
│   ├── service/
│   │   ├── AuthService.java
│   │   ├── HardwareService.java
│   │   ├── ProjectService.java
│   │   ├── DeviceService.java
│   │   └── impl/
│   │       ├── AuthServiceImpl.java
│   │       ├── HardwareServiceImpl.java
│   │       ├── ProjectServiceImpl.java
│   │       └── DeviceServiceImpl.java
│   └── mapper/
│       ├── ProjectMapper.java
│       ├── DeviceMapper.java
│       └── MeasurementMapper.java
├── infrastructure/
│   ├── repository/
│   │   ├── UserRepository.java
│   │   ├── ProjectRepository.java
│   │   ├── DeviceRepository.java
│   │   ├── MeasurementRepository.java
│   │   └── InstitutionalDomainRepository.java
│   ├── security/
│   │   ├── JwtService.java
│   │   ├── JwtAuthFilter.java
│   │   ├── ApiTokenAuthFilter.java
│   │   └── UserDetailsServiceImpl.java
│   └── exception/
│       ├── GlobalExceptionHandler.java
│       └── ErrorResponseDTO.java
├── web/
│   └── controller/
│       ├── AuthController.java
│       ├── HardwareController.java
│       ├── ProjectController.java
│       └── DeviceController.java
└── AgroSenseApplication.java
```

---

## 🗄️ ENTIDADES JPA (com JSONB)

### IMPORTANTE:

- Use `@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor` do Lombok em todas as entidades
- Use `@Column(nullable = false)` nas entidades (NÃO use @NotBlank em entidades — reserve para DTOs)
- Use `@JdbcTypeCode(SqlTypes.JSON)` do Hibernate 6 para campos JSONB
- Todos os campos `@Id` devem usar `strategy = GenerationType.IDENTITY`

### User.java

```java
@Entity
@Table(name = "users")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class User implements UserDetails {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(unique = true, nullable = false)
    private String apiToken; // UUID gerado automaticamente no cadastro

    @Column(nullable = false)
    private String name;

    // Implementar todos os métodos de UserDetails:
    // getAuthorities() → retorna lista vazia (sem roles por enquanto)
    // getPassword() → retorna passwordHash
    // getUsername() → retorna email
    // isAccountNonExpired(), isAccountNonLocked(),
    // isCredentialsNonExpired(), isEnabled() → todos retornam true
}
```

### Project.java

```java
@Entity
@Table(name = "projects")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class Project {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;
}
```

### Device.java

```java
@Entity
@Table(name = "devices")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class Device {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String macAddress; // = hardware_id do ESP32

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @ManyToOne(optional = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project; // Nullable — dispositivo pode existir sem projeto

    private String nickname;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> manifest; // Manifesto dinâmico do dispositivo

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> config;
    // Exemplo: {"update_interval_sec": 3600, "actuators": {"rele_bomba": "OFF"}}
    // Inicializar com {"update_interval_sec": 3600} na criação

    private LocalDateTime lastSeen;

    // CAMPOS PARA CONTROLE DE newConfig:
    private LocalDateTime configUpdatedAt; // atualizado quando POST /command é chamado
    private LocalDateTime lastDataAt;      // atualizado quando POST /hw/data é chamado
    // newConfig = configUpdatedAt != null && configUpdatedAt.isAfter(lastDataAt)
}
```

### Measurement.java

```java
@Entity
@Table(name = "measurements")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class Measurement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> data;
    // Exemplo: {"sensor_temp_ar": 28.5, "sensor_solo_1": 45.2, "rele_bomba": "OFF"}
}
```

### InstitutionalDomain.java

```java
@Entity
@Table(name = "institutional_domains")
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class InstitutionalDomain {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String domain; // ex: "ufmg.br", "usp.br"
}
```

---

## 📋 DTOs (Records Java)

```java
// ── AUTH ──────────────────────────────────────────────────────────────────────
public record RegisterRequestDTO(
    @NotBlank String name,
    @Email @NotBlank String email,
    @Size(min = 8) @NotBlank String password
) {}

public record LoginRequestDTO(
    @Email @NotBlank String email,
    @NotBlank String password
) {}

public record LoginResponseDTO(
    String accessToken,
    String refreshToken,
    Long expiresIn
) {}

public record RegisterResponseDTO(
    Long id,
    String name,
    String email,
    String apiToken
) {}

// ── HARDWARE ──────────────────────────────────────────────────────────────────
public record ManifestRequestDTO(
    @NotBlank String hardwareId,
    String model,
    List<Map<String, Object>> components
) {}

public record HardwareDataRequestDTO(
    @NotBlank String hardwareId,
    @NotNull Map<String, Object> readings
) {}

public record HardwareDataResponseDTO(
    Boolean newConfig
) {}

public record ConfigDTO(
    Integer updateIntervalSec,
    Map<String, String> actuators
) {}

public record HardwareRegisterResponseDTO(
    String status,
    ConfigDTO config
) {}

// ── PROJECTS ──────────────────────────────────────────────────────────────────
public record ProjectRequestDTO(
    @NotBlank String title,
    String description
) {}

public record ProjectResponseDTO(
    Long id,
    String title,
    String description,
    Long ownerId
) {}

// ── DEVICES ───────────────────────────────────────────────────────────────────
public record DevicePatchDTO(
    String nickname,
    Long projectId
) {}

public record DeviceResponseDTO(
    Long id,
    String macAddress,
    String nickname,
    String lastSeen,
    Long projectId,
    Long ownerId
) {}

public record MeasurementResponseDTO(
    LocalDateTime timestamp,
    Map<String, Object> data
) {}

public record CommandRequestDTO(
    @NotBlank String actuatorId,
    @NotBlank String value
) {}
```

---

## 🔐 SEGURANÇA

### JwtService.java

- Usar `io.jsonwebtoken` (JJWT 0.12.3)
- Métodos: `generateAccessToken(User user)`, `generateRefreshToken(User user)`, `extractUsername(String token)`, `isTokenValid(String token, UserDetails userDetails)`
- Segredo via `@Value("${jwt.secret}")`, expiração via `@Value("${jwt.expiration-ms}")`

### JwtAuthFilter.java (OncePerRequestFilter)

- Lê header `Authorization: Bearer <token>`
- Extrai username (email), carrega `UserDetails`, valida token
- Injeta `UsernamePasswordAuthenticationToken` no `SecurityContextHolder`
- Ignora paths que começam com `/api/v1/auth/` e `/api/v1/hw/`

### ApiTokenAuthFilter.java (OncePerRequestFilter)

- Lê header `X-Agro-Token`
- Busca `User` via `userRepository.findByApiToken(token)`
- Se encontrado, injeta `UsernamePasswordAuthenticationToken` no `SecurityContextHolder`
- Só executa para paths `/api/v1/hw/**`

### SecurityConfig.java

```java
// Regras de autorização:
http
  .csrf(csrf -> csrf.disable())
  .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
  .authorizeHttpRequests(auth -> auth
    .requestMatchers("/api/v1/auth/**").permitAll()
    .requestMatchers("/api/v1/hw/**").permitAll() // segurança feita pelo ApiTokenAuthFilter
    .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
    .anyRequest().authenticated()
  )
  .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
  .addFilterBefore(apiTokenAuthFilter, JwtAuthFilter.class);
```

---

## 📡 ENDPOINTS — ESPECIFICAÇÃO COMPLETA

### Auth Controller — `/api/v1/auth`

**POST /api/v1/auth/register**

- Body: `RegisterRequestDTO`
- Valida se o domínio do email existe em `InstitutionalDomain` (parte após "@")
- Gera `apiToken = UUID.randomUUID().toString()` automaticamente
- Encode senha com `BCryptPasswordEncoder`
- Response 201: `RegisterResponseDTO`

**POST /api/v1/auth/login**

- Body: `LoginRequestDTO`
- Autentica com `AuthenticationManager`
- Response 200: `LoginResponseDTO { accessToken, refreshToken, expiresIn }`

---

### Hardware Controller — `/api/v1/hw` (Header: X-Agro-Token)

**POST /api/v1/hw/register**

- Header: `X-Agro-Token: <token>`
- Body:

```json
{
  "hardware_id": "ESP32_A1B2C3",
  "model": "Node-Six-Pro",
  "components": [
    {
      "id": "sensor_temp_ar",
      "type": "sensor",
      "name": "Temperatura do Ar",
      "unit": "°C",
      "min": -10,
      "max": 80
    },
    {
      "id": "sensor_solo_1",
      "type": "sensor",
      "name": "Umidade Solo Vaso 1",
      "unit": "%"
    },
    {
      "id": "rele_bomba",
      "type": "actuator",
      "name": "Bomba de Irrigação",
      "commands": ["ON", "OFF"],
      "default": "OFF"
    }
  ]
}
```

- Comportamento do Service:
  1. Recupera User autenticado do SecurityContext (injetado pelo ApiTokenAuthFilter)
  2. `deviceRepository.findByMacAddress(hardwareId)` → cria se não existir
  3. Atualiza `device.manifest` com o JSON recebido
  4. Se device novo: inicializa `device.config = {"update_interval_sec": 3600, "actuators": {}}`
  5. Associa `device.owner = user`
  6. Salva e retorna config atual
- Response 200:

```json
{
  "status": "registered",
  "config": {
    "update_interval_sec": 3600,
    "actuators": { "rele_bomba": "OFF" }
  }
}
```

**POST /api/v1/hw/data**

- Header: `X-Agro-Token: <token>`
- Body:

```json
{
  "hardware_id": "ESP32_A1B2C3",
  "readings": {
    "sensor_temp_ar": 28.5,
    "sensor_solo_1": 45.2,
    "rele_bomba": "OFF"
  }
}
```

- Comportamento do Service:
  1. Busca Device por `macAddress`
  2. Cria `Measurement` com `timestamp = LocalDateTime.now()` e `data = readings`
  3. Atualiza `device.lastSeen = now()` e `device.lastDataAt = now()`
  4. Calcula `newConfig = device.configUpdatedAt != null && device.configUpdatedAt.isAfter(device.lastDataAt)`
  5. Salva e retorna
- Response 201: `{ "new_config": false }`

**GET /api/v1/hw/config?hw_id=ESP32_A1B2C3**

- Header: `X-Agro-Token: <token>`
- Comportamento: busca Device por `macAddress`, retorna `device.config`
- Response 200:

```json
{ "update_interval_sec": 1800, "actuators": { "rele_bomba": "ON" } }
```

---

### Project Controller — `/api/v1/projects` (JWT)

```
GET    /api/v1/projects       → List<ProjectResponseDTO> (filtra por owner = usuário autenticado)
POST   /api/v1/projects       → @Valid ProjectRequestDTO  → ProjectResponseDTO (201)
PUT    /api/v1/projects/{id}  → @Valid ProjectRequestDTO  → ProjectResponseDTO (200)
DELETE /api/v1/projects/{id}  → 204 No Content
```

- Verificar sempre: `project.getOwner().getId().equals(currentUser.getId())`, senão lançar `AccessDeniedException`

---

### Device Controller — `/api/v1/devices` (JWT)

```
GET   /api/v1/devices                   → List<DeviceResponseDTO> (filtra por owner)
PATCH /api/v1/devices/{id}              → DevicePatchDTO → DeviceResponseDTO (200)
GET   /api/v1/devices/{id}/manifest     → Map<String, Object> (200)
GET   /api/v1/devices/{id}/readings     → List<MeasurementResponseDTO>
      ?start_date=2025-10-20T00:00:00Z
      &end_date=2025-10-21T00:00:00Z
POST  /api/v1/devices/{id}/command      → @Valid CommandRequestDTO → 200 OK
```

- `PATCH`: atualiza `nickname` e/ou `projectId` (null = desvincula do projeto)
- `POST /command`: atualiza `device.config[actuatorId] = value` e `device.configUpdatedAt = now()`
- Verificar owner em todos os endpoints

---

## 🗃️ MIGRATIONS FLYWAY

Crie em `src/main/resources/db/migration/`:

### V1\_\_create_users.sql

```sql
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    api_token VARCHAR(255) NOT NULL UNIQUE
);
```

### V2\_\_create_institutional_domains.sql

```sql
CREATE TABLE institutional_domains (
    id BIGSERIAL PRIMARY KEY,
    domain VARCHAR(255) NOT NULL UNIQUE
);
INSERT INTO institutional_domains (domain) VALUES ('ufmg.br'), ('usp.br'), ('gmail.com');
```

### V3\_\_create_projects.sql

```sql
CREATE TABLE projects (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    owner_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE
);
```

### V4\_\_create_devices.sql

```sql
CREATE TABLE devices (
    id BIGSERIAL PRIMARY KEY,
    mac_address VARCHAR(255) NOT NULL UNIQUE,
    owner_id BIGINT NOT NULL REFERENCES users(id),
    project_id BIGINT REFERENCES projects(id) ON DELETE SET NULL,
    nickname VARCHAR(255),
    manifest JSONB,
    config JSONB NOT NULL DEFAULT '{"update_interval_sec": 3600}'::jsonb,
    last_seen TIMESTAMP,
    config_updated_at TIMESTAMP,
    last_data_at TIMESTAMP
);
```

### V5\_\_create_measurements.sql

```sql
CREATE TABLE measurements (
    id BIGSERIAL PRIMARY KEY,
    device_id BIGINT NOT NULL REFERENCES devices(id) ON DELETE CASCADE,
    timestamp TIMESTAMP NOT NULL,
    data JSONB NOT NULL
);
CREATE INDEX idx_measurements_device_timestamp ON measurements(device_id, timestamp);
```

---

## ⚙️ application.yml

```yaml
spring:
  datasource:
    url: ${DATABASE_URL:jdbc:postgresql://localhost:5432/agrosense}
    username: ${DATABASE_USER:agrosense}
    password: ${DATABASE_PASS:agrosense}
  jpa:
    hibernate:
      ddl-auto: none
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        format_sql: true
    show-sql: false
  flyway:
    enabled: true
    locations: classpath:db/migration
  jackson:
    property-naming-strategy: SNAKE_CASE

jwt:
  secret: ${JWT_SECRET:chave-secreta-minimo-256-bits-para-hmac-sha256-aqui}
  expiration-ms: 900000
  refresh-expiration-ms: 604800000

springdoc:
  swagger-ui:
    path: /swagger-ui.html
  api-docs:
    path: /v3/api-docs

server:
  port: 8080
```

---

## 🐳 Dockerfile

```dockerfile
FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app
COPY target/agrosense-api-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

---

## 🐳 docker-compose.yml

```yaml
version: "3.8"

services:
  db:
    image: postgres:15-alpine
    container_name: agrosense-db
    environment:
      POSTGRES_DB: agrosense
      POSTGRES_USER: agrosense
      POSTGRES_PASSWORD: agrosense
    ports:
      - "5432:5432"
    volumes:
      - pgdata:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U agrosense"]
      interval: 10s
      timeout: 5s
      retries: 5

  api:
    build: .
    container_name: agrosense-api
    ports:
      - "8080:8080"
    environment:
      DATABASE_URL: jdbc:postgresql://db:5432/agrosense
      DATABASE_USER: agrosense
      DATABASE_PASS: agrosense
      JWT_SECRET: sua-chave-secreta-minimo-256-bits-aqui
    depends_on:
      db:
        condition: service_healthy

volumes:
  pgdata:
```

---

## 📦 pom.xml — Dependências e Build

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
         https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.4.0</version>
    </parent>

    <groupId>com.agrosense</groupId>
    <artifactId>agrosense-api</artifactId>
    <version>1.0.0</version>
    <packaging>jar</packaging>

    <properties>
        <java.version>21</java.version>
        <mapstruct.version>1.5.5.Final</mapstruct.version>
        <lombok.version>1.18.34</lombok.version>
    </properties>

    <dependencies>
        <!-- Spring Boot Starters -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>

        <!-- PostgreSQL -->
        <dependency>
            <groupId>org.postgresql</groupId>
            <artifactId>postgresql</artifactId>
            <scope>runtime</scope>
        </dependency>

        <!-- Flyway + PostgreSQL Support (Flyway 10+) -->
        <dependency>
            <groupId>org.flywaydb</groupId>
            <artifactId>flyway-core</artifactId>
        </dependency>
        <dependency>
            <groupId>org.flywaydb</groupId>
            <artifactId>flyway-database-postgresql</artifactId>
        </dependency>

        <!-- JWT -->
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-api</artifactId>
            <version>0.12.3</version>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-impl</artifactId>
            <version>0.12.3</version>
            <scope>runtime</scope>
        </dependency>
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt-jackson</artifactId>
            <version>0.12.3</version>
            <scope>runtime</scope>
        </dependency>

        <!-- MapStruct -->
        <dependency>
            <groupId>org.mapstruct</groupId>
            <artifactId>mapstruct</artifactId>
            <version>${mapstruct.version}</version>
        </dependency>

        <!-- Lombok -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <version>${lombok.version}</version>
            <optional>true</optional>
        </dependency>

        <!-- SpringDoc OpenAPI / Swagger UI -->
        <dependency>
            <groupId>org.springdoc</groupId>
            <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
            <version>2.5.0</version>
        </dependency>

        <!-- Testes -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.springframework.security</groupId>
            <artifactId>spring-security-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <excludes>
                        <exclude>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </exclude>
                    </excludes>
                </configuration>
            </plugin>

            <!-- CRÍTICO: MapStruct + Lombok Annotation Processors -->
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <configuration>
                    <source>21</source>
                    <target>21</target>
                    <annotationProcessorPaths>
                        <path>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                            <version>${lombok.version}</version>
                        </path>
                        <path>
                            <groupId>org.mapstruct</groupId>
                            <artifactId>mapstruct-processor</artifactId>
                            <version>${mapstruct.version}</version>
                        </path>
                    </annotationProcessorPaths>
                    <compilerArgs>
                        <arg>-Amapstruct.defaultComponentModel=spring</arg>
                    </compilerArgs>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

---

## ✅ REGRAS DE IMPLEMENTAÇÃO (Obrigatórias)

1. **Controllers**: injetar apenas o Service. Zero lógica de negócio no Controller.
2. **Services**: retornar sempre DTOs, nunca Entities. Usar MapStruct para conversão.
3. **`@Valid`**: usar `@Valid @RequestBody` em TODOS os endpoints que recebem body.
4. **Autorização por recurso**: verificar `resource.getOwner().getId().equals(currentUser.getId())` antes de qualquer operação. Lançar `AccessDeniedException` se falhar.
5. **GlobalExceptionHandler** (`@RestControllerAdvice`) deve tratar:
   - `EntityNotFoundException` → 404 com mensagem descritiva
   - `AccessDeniedException` → 403
   - `MethodArgumentNotValidException` → 400 com lista de erros de validação
   - `Exception` genérica → 500
6. **Swagger**: todos os endpoints devem ter `@Operation(summary = "...")` e `@ApiResponse(responseCode = "...", description = "...")`
7. **apiToken**: gerado com `UUID.randomUUID().toString()` no `AuthServiceImpl.register()`
8. **config inicial**: ao criar Device, inicializar `config = new HashMap<>()` com `{"update_interval_sec": 3600}`
9. **snake_case**: Jackson configurado com `SNAKE_CASE` no `application.yml` — não usar `@JsonProperty` manualmente nos Records.
10. **UserDetailsServiceImpl**: implementar `loadUserByUsername(email)` buscando por email no `UserRepository`.

---

## 📌 EXEMPLOS DE FLUXO ESPERADO

### Fluxo 1 — ESP32 se conecta pela primeira vez:

1. `POST /api/v1/hw/register` com header `X-Agro-Token` e body do manifesto
2. API cria Device, salva manifest, retorna config padrão

### Fluxo 2 — ESP32 envia leitura periódica:

1. `POST /api/v1/hw/data` com readings
2. API salva Measurement, verifica se config mudou, retorna `new_config: true/false`
3. Se `new_config: true`, ESP32 chama `GET /api/v1/hw/config?hw_id=...`

### Fluxo 3 — Usuário aciona bomba pela plataforma web:

1. `POST /api/v1/devices/{id}/command` com `{ "actuator_id": "rele_bomba", "value": "ON" }`
2. API atualiza `device.config["rele_bomba"] = "ON"` e `device.configUpdatedAt = now()`
3. Próximo ciclo do ESP32 recebe `new_config: true` e busca config atualizada

---

Gere o projeto completo, arquivo por arquivo, com todos os pacotes descritos.
Não omita nenhum arquivo. Não use comentários "// implementar depois".
Todo o código deve ser funcional e compilável.
