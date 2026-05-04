# AgroSense API — Relatório de Usabilidade
**Data:** 2026-05-04 | **Versão analisada:** 1.0.0 (skeleton funcional)

---

## 1. Status Geral

| Categoria | Status |
|---|---|
| Compilação (estrutura) | ✅ Completa |
| Endpoints implementados | ✅ 15 rotas |
| Segurança (JWT + API Token) | ✅ Funcional |
| Banco de dados (Flyway V1–V5) | ✅ Migrations completas |
| Testes automatizados | ❌ Ausente |
| CORS para React frontend | ❌ Ausente |
| Refresh token endpoint | ❌ Ausente |
| Paginação nos endpoints | ⚠️ Parcial |

---

## 2. Inventário de Endpoints

### Auth — `/api/v1/auth` (público)
| Método | Rota | Descrição |
|---|---|---|
| POST | `/register` | Cadastra usuário com validação de domínio institucional |
| POST | `/login` | Autentica e retorna JWT access + refresh token |

### Projects — `/api/v1/projects` (JWT obrigatório)
| Método | Rota | Descrição |
|---|---|---|
| GET | `/` | Lista projetos do usuário autenticado |
| POST | `/` | Cria novo projeto |
| PUT | `/{id}` | Atualiza projeto (verifica ownership) |
| DELETE | `/{id}` | Remove projeto (cascade em devices) |

### Devices — `/api/v1/devices` (JWT obrigatório)
| Método | Rota | Descrição |
|---|---|---|
| GET | `/` | Lista dispositivos do usuário |
| GET | `/{id}` | Retorna dispositivo específico |
| PATCH | `/{id}` | Atualiza nickname e/ou project_id |
| GET | `/{id}/readings?start=&end=` | Leituras por intervalo de tempo |
| GET | `/{id}/manifest` | Retorna manifest do dispositivo |
| POST | `/{id}/command` | Envia comando para atuador (atualiza config JSONB) |

### Hardware — `/api/v1/hw` (X-Agro-Token obrigatório)
| Método | Rota | Descrição |
|---|---|---|
| POST | `/register` | ESP32 registra/atualiza seu manifest |
| POST | `/data` | ESP32 envia leituras de sensores |
| GET | `/config?hw_id=` | ESP32 busca configuração de atuadores |

---

## 3. Análise de Funcionalidade

### ✅ O que está correto

**Autenticação dupla bem implementada:**
- JWT via `Authorization: Bearer <token>` para clientes web
- `X-Agro-Token` (UUID gerado no registro) para ESP32
- Filtros separados: `JwtAuthFilter` e `ApiTokenAuthFilter`, ambos como `OncePerRequestFilter`
- `ApiTokenAuthFilter.shouldNotFilter()` restringe corretamente ao path `/api/v1/hw/**`

**Flag `newConfig` correta:**
```java
boolean newConfig = device.getConfigUpdatedAt() != null &&
    (device.getLastDataAt() == null ||
     device.getConfigUpdatedAt().isAfter(device.getLastDataAt()));
```
- O ESP32 recebe `newConfig: true` se a config foi atualizada após o último envio de dados

**JSONB fields com Hibernate:**
- `@JdbcTypeCode(SqlTypes.JSON)` + `@Column(columnDefinition = "jsonb")` corretos para PostgreSQL
- `manifest`, `config` e `data` usam `Map<String, Object>`

**Ownership validation consistente:**
- Todos os endpoints de Device e Project validam propriedade antes de operar
- `AccessDeniedException` lançada e capturada pelo `GlobalExceptionHandler` → HTTP 403

**Domínio institucional:**
- Registro só aceita e-mails de domínios na tabela `institutional_domains`
- Seeded com: `ufmg.br`, `usp.br`, `gmail.com`

**Migrations Flyway V1–V5 completas:**
- Tabelas: `users`, `institutional_domains`, `projects`, `devices`, `measurements`
- Index `idx_measurements_device_timestamp` para performance de queries

**Clean Architecture respeitada:**
- Controllers: zero lógica de negócio
- Services: retornam DTOs via MapStruct
- Entities nunca expostas pela API

---

## 4. Problemas Identificados

### ❌ Crítico

**C1 — Refresh token sem endpoint**
- `LoginResponseDTO` retorna `refresh_token`, mas não existe `POST /api/v1/auth/refresh`
- O cliente recebe o token mas não consegue renová-lo; após 15 minutos (`expiration-ms: 900000`) precisa fazer login novamente

**C2 — CORS não configurado**
- `SecurityConfig` não declara nenhuma política de CORS
- O React frontend em `localhost:3000` (ou qualquer origem diferente) receberá erros de CORS em todas as requisições
- `AbstractHttpConfigurer::disable` usado para CSRF (correto para stateless), mas CORS precisa ser explicitamente habilitado

**C3 — Nenhum teste automatizado**
- Pasta `src/test/` existe mas está vazia
- Impossível garantir regressões em refactorings

### ⚠️ Médio

**M1 — Medições sem paginação**
- `GET /api/v1/devices/{id}/readings` retorna todos os registros no intervalo
- Em IoT com envio frequente (ex: a cada 1 min por 30 dias = 43.200 registros), isso pode causar timeout e OOM
- Recomendação: `Pageable` + `Page<MeasurementResponseDTO>`

**M2 — Nenhuma validação de datas em `/readings`**
- `start` e `end` são `LocalDateTime` query params sem anotação `@DateTimeFormat` nem validação de que `start < end`
- Se o cliente omitir um dos parâmetros, Spring lança `MethodArgumentTypeMismatchException` não tratada pelo handler atual

**M3 — Re-registro troca owner sem verificação**
- Em `HardwareServiceImpl.registerDevice`, quando um MAC já existe, o `owner` é sobrescrito pelo usuário atual:
  ```java
  device.setOwner(currentUser); // ← sobrescreve owner original
  ```
- Um ESP32 roubado pode ser re-vinculado por outro usuário

**M4 — JWT secret fraco no docker-compose**
- `JWT_SECRET: sua-chave-secreta-minimo-256-bits-aqui` é 45 chars (≥256 bits em UTF-8, mas totalmente previsível)
- O `application.yml` tem um default similar
- Em produção, `JWT_SECRET` deve ser gerado com `openssl rand -base64 32`

**M5 — `DevicePatchDTO.projectId = null` é ambíguo**
- Não há como distinguir "não informou `project_id`" de "quer desvincular o projeto"
- A implementação atual trata `null` como "desvincular" (pode ser intencional, mas precisa de documentação)

### 💡 Melhorias sugeridas

**S1 — Sem endpoint `DELETE /api/v1/devices/{id}`**
- Usuário não consegue remover dispositivos pela API web

**S2 — `lastSeen` não atualizado no `/hw/register`**
- O registro/atualização de manifest não atualiza `last_seen`, apenas `/hw/data` atualiza

**S3 — `HardwareController` não valida ownership no `/hw/config`**
- Qualquer usuário autenticado via `X-Agro-Token` pode buscar config de qualquer `hw_id`
- Deveria verificar `device.getOwner().getId().equals(currentUser.getId())`

**S4 — `expiresIn` hardcoded como `900L` (segundos)**
- `LoginResponseDTO` retorna `expires_in: 900` mas é derivado de `expirationMs: 900000` ms
- Se o valor mudar no `application.yml`, `LoginResponseDTO` não reflete automaticamente

**S5 — Sem logging estruturado**
- Nenhuma dependência de SLF4J/Logback configurada além do padrão Spring Boot
- Em produção, logs de autenticação falha e erros de negócio são essenciais para auditoria

---

## 5. Matriz de Risco

| ID | Severidade | Impacto | Esforço de Correção |
|---|---|---|---|
| C1 — Sem refresh endpoint | Alta | UX quebrada após 15 min | Médio |
| C2 — Sem CORS | Alta | Frontend inoperante | Baixo |
| C3 — Sem testes | Alta | Regressões silenciosas | Alto |
| M1 — Sem paginação | Média | OOM em produção | Médio |
| M2 — Datas sem validação | Média | 500 em requests malformados | Baixo |
| M3 — Owner sobrescrito | Média | Risco de segurança | Baixo |
| M4 — Secret fraco | Média | Comprometimento de tokens | Baixo |

---

## 6. Dependências e Infraestrutura

| Item | Status |
|---|---|
| `pom.xml` — Spring Boot 3.x | ✅ |
| `pom.xml` — MapStruct + Lombok annotation processors | ✅ Declarados em `maven-compiler-plugin` |
| `pom.xml` — JJWT 0.12.3 | ✅ |
| `pom.xml` — SpringDoc OpenAPI | ✅ |
| `docker-compose.yml` — PostgreSQL 15 com healthcheck | ✅ |
| `application.yml` — `ddl-auto: none` + Flyway habilitado | ✅ |
| Swagger UI em `/swagger-ui.html` | ✅ |
| Dois security schemes no Swagger (JWT + X-Agro-Token) | ✅ |

---

## 7. Recomendações Prioritárias

1. **Adicionar CORS** em `SecurityConfig`:
   ```java
   http.cors(cors -> cors.configurationSource(request -> {
       CorsConfiguration config = new CorsConfiguration();
       config.setAllowedOrigins(List.of("http://localhost:3000"));
       config.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
       config.setAllowedHeaders(List.of("*"));
       return config;
   }))
   ```

2. **Criar `POST /api/v1/auth/refresh`** que valida o `refresh_token` e retorna novo `access_token`

3. **Adicionar paginação** em `GET /api/v1/devices/{id}/readings` com `?page=0&size=50`

4. **Escrever testes** de integração para `AuthServiceImpl` e testes unitários para `HardwareServiceImpl`

5. **Verificar ownership** em `GET /api/v1/hw/config`
