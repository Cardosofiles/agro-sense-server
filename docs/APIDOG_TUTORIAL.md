# Tutorial APIdog — AgroSense API

> **Versão:** 1.0.0 | **Base URL:** `http://localhost:8080` | **Stack:** Java 21 + Spring Boot 3.4 + PostgreSQL 15

---

## Visão geral antes de começar

A AgroSense API tem **dois mecanismos de autenticação distintos** que coexistem:

| Quem usa | Mecanismo | Header | Validade |
|---|---|---|---|
| App Web / APIdog | JWT Bearer Token | `Authorization: Bearer <token>` | 15 min (access) / 7 dias (refresh) |
| ESP32 embarcado | API Key UUID | `X-Agro-Token: <uuid>` | Permanente por usuário |

O `api_token` (UUID) é gerado **uma única vez** no cadastro. O JWT é renovado a cada login. Nunca confunda os dois — endpoints `/hw/*` rejeitam JWT, e endpoints `/api/v1/*` rejeitam `X-Agro-Token`.

### Ciclo de vida completo

```
[Cadastro] → [Login] → [Criar Projeto]
                              ↓
                    [ESP32 faz boot → /hw/register]
                              ↓
                    [Vincular Device ao Projeto]
                              ↓
            ┌─────────────────────────────────────┐
            │  LOOP do ESP32:                     │
            │  POST /hw/data → new_config?        │
            │       ↙ false         ↘ true        │
            │  continua        GET /hw/config      │
            │                  aplica atuadores   │
            └─────────────────────────────────────┘
                              ↑
               [Web app: POST /devices/{id}/command]
```

---

## Pré-requisitos

1. **PostgreSQL rodando** (Docker recomendado):
   ```bash
   docker compose up db -d
   ```
2. **API rodando**:
   ```bash
   ./mvnw spring-boot:run
   # ou
   docker compose up --build
   ```
3. **Swagger UI disponível** em: `http://localhost:8080/swagger-ui.html`

---

## Parte 1 — Configurar o APIdog

### 1.1 Importar a coleção

1. Abra o APIdog → **New Project** → **Import**
2. Selecione **OpenAPI / Swagger** → escolha `agrosense-apidog.json`
3. Confirme — 4 pastas são criadas automaticamente:
   - `Auth` — endpoints públicos
   - `Projects` — requer JWT
   - `Devices` — requer JWT
   - `Hardware` — requer X-Agro-Token

### 1.2 Criar o Environment

**Environments** → **New Environment** → nome: `AgroSense Local`

Adicione estas variáveis (todas começam vazias exceto onde indicado):

| Variável | Valor inicial | Descrição |
|---|---|---|
| `base_url` | `http://localhost:8080` | URL base — nunca muda localmente |
| `access_token` | *(vazio)* | JWT — preenchido automaticamente pelo script de login |
| `refresh_token` | *(vazio)* | JWT refresh — preenchido automaticamente |
| `api_token` | *(vazio)* | UUID do ESP32 — preenchido no cadastro, **nunca muda** |
| `project_id` | *(vazio)* | ID do projeto — preenchido após criação |
| `device_id` | *(vazio)* | ID do device — preenchido após listar devices |
| `device_mac` | `AA:BB:CC:DD:EE:FF` | MAC simulado do ESP32 |

> **Dica:** Ative o environment `AgroSense Local` antes de fazer qualquer requisição.

### 1.3 Configurar autenticação global (herança de pastas)

O APIdog suporta herança de auth por pasta — configure uma vez, funciona em todas:

**JWT para pastas Projects e Devices:**
1. Clique na pasta **AgroSense API** (raiz) → `...` → **Edit**
2. Aba **Auth** → tipo: **Bearer Token** → valor: `{{access_token}}`
3. Salvar

**X-Agro-Token para pasta Hardware** (sobrescreve o Bearer herdado):
1. Clique na pasta **Hardware** → `...` → **Edit**
2. Aba **Auth** → tipo: **API Key**
3. Preencha: Key = `X-Agro-Token` | Value = `{{api_token}}` | Add to: **Header**
4. Salvar

> Os endpoints `/hw/*` agora usam automaticamente o `api_token` sem precisar setar header manualmente.

---

## Parte 2 — Fluxo passo a passo

### Passo 1 — Registrar usuário

**`POST {{base_url}}/api/v1/auth/register`**

```json
{
  "name": "João Silva",
  "email": "joao@ufmg.br",
  "password": "senha1234"
}
```

> O e-mail deve ter domínio permitido na tabela `institutional_domains` (ex: `ufmg.br`, `usp.br`, `gmail.com`).
> Domínios não cadastrados retornam `400 - Email domain not allowed`.

**Resposta esperada `201`:**
```json
{
  "id": 1,
  "name": "João Silva",
  "email": "joao@ufmg.br",
  "api_token": "550e8400-e29b-41d4-a716-446655440000"
}
```

**Post-response script** — captura o `api_token` do ESP32:
```javascript
const res = pm.response.json();
pm.environment.set("api_token", res.api_token);
console.log("api_token salvo:", res.api_token);
```

> **IMPORTANTE:** O `api_token` aparece **apenas aqui**. Salve-o. É o token permanente do ESP32.

---

### Passo 2 — Login (obter JWT)

**`POST {{base_url}}/api/v1/auth/login`**

```json
{
  "email": "joao@ufmg.br",
  "password": "senha1234"
}
```

**Resposta esperada `200`:**
```json
{
  "access_token": "eyJhbGciOiJIUzI1NiJ9...",
  "refresh_token": "eyJhbGciOiJIUzI1NiJ9...",
  "expires_in": 900
}
```

O `access_token` expira em **15 minutos** (900s). Repita o login quando expirar.

**Post-response script** — captura ambos os tokens:
```javascript
const res = pm.response.json();
pm.environment.set("access_token", res.access_token);
pm.environment.set("refresh_token", res.refresh_token);
console.log("JWT salvo. Expira em:", res.expires_in, "segundos");
```

---

### Passo 3 — Criar projeto

**`POST {{base_url}}/api/v1/projects`**
*(Auth Bearer herdado automaticamente)*

```json
{
  "title": "Estação Meteorológica Campo A",
  "description": "Monitoramento de temperatura e umidade no campo A"
}
```

**Resposta esperada `201`:**
```json
{
  "id": 1,
  "title": "Estação Meteorológica Campo A",
  "description": "Monitoramento de temperatura e umidade no campo A",
  "owner_id": 1
}
```

**Post-response script:**
```javascript
const res = pm.response.json();
pm.environment.set("project_id", res.id);
console.log("project_id salvo:", res.id);
```

---

### Passo 4 — Registrar o ESP32 (boot do hardware)

**`POST {{base_url}}/api/v1/hw/register`**
*(Auth X-Agro-Token herdado automaticamente da pasta Hardware)*

Este endpoint simula o **boot do ESP32**. Ele cria o device no banco na primeira chamada e atualiza o manifest nas chamadas seguintes.

```json
{
  "hardware_id": "{{device_mac}}",
  "model": "ESP32-WROOM-32",
  "components": [
    {"type": "sensor", "name": "DHT22", "pin": 4},
    {"type": "actuator", "name": "relay_1", "pin": 5}
  ]
}
```

**Resposta esperada `200`:**
```json
{
  "status": "registered",
  "config": {
    "update_interval_sec": 3600,
    "actuators": {}
  }
}
```

> O `config` retornado é a configuração inicial que o ESP32 usa para configurar seus atuadores.

---

### Passo 5 — Buscar o ID do device criado

**`GET {{base_url}}/api/v1/devices`**

Lista todos os devices do usuário autenticado. O device criado no Passo 4 aparece aqui.

**Post-response script:**
```javascript
const devices = pm.response.json();
if (devices.length > 0) {
  pm.environment.set("device_id", devices[0].id);
  console.log("device_id salvo:", devices[0].id);
  console.log("MAC address:", devices[0].mac_address);
} else {
  console.warn("Nenhum device encontrado — execute o Passo 4 primeiro");
}
```

---

### Passo 6 — Vincular device ao projeto e dar nickname

**`PATCH {{base_url}}/api/v1/devices/{{device_id}}`**

```json
{
  "nickname": "Sensor Estufa 1",
  "project_id": "{{project_id}}"
}
```

**Exemplos de uso do PATCH:**

| Intenção | Body |
|---|---|
| Só nickname | `{"nickname": "Sensor Campo B"}` |
| Só vincular projeto | `{"project_id": 2}` |
| Desvincular projeto | `{"project_id": null}` |
| Ambos | `{"nickname": "...", "project_id": 3}` |

---

### Passo 7 — ESP32 envia leituras de sensores

**`POST {{base_url}}/api/v1/hw/data`**

O corpo `readings` é **livre (JSONB)** — o firmware define quais sensores existem.

```json
{
  "hardware_id": "{{device_mac}}",
  "readings": {
    "temperature": 23.5,
    "humidity": 68.2,
    "soil_moisture": 45.0
  }
}
```

**Resposta `201` — dois cenários:**

```json
{ "new_config": false }
```
→ Nada a fazer. Continuar enviando dados no próximo ciclo.

```json
{ "new_config": true }
```
→ O app web enviou um comando de atuação. **Execute o Passo 9 imediatamente.**

> A flag `new_config` é `true` quando `config_updated_at > last_data_at` no banco.

---

### Passo 8 — Web app envia comando para atuador

**`POST {{base_url}}/api/v1/devices/{{device_id}}/command`**
*(Auth JWT — executado pelo app web, não pelo ESP32)*

```json
{
  "actuator_id": "relay_1",
  "value": "ON"
}
```

Esse comando atualiza o campo `actuators` no JSONB de config do device e seta `config_updated_at`. Na próxima vez que o ESP32 chamar `/hw/data`, receberá `new_config: true`.

**Resposta esperada `200`** (sem corpo — comando registrado).

---

### Passo 9 — ESP32 busca nova configuração

**`GET {{base_url}}/api/v1/hw/config?hw_id={{device_mac}}`**
*(Chamado pelo ESP32 quando recebe `new_config: true`)*

**Resposta esperada `200`:**
```json
{
  "update_interval_sec": 3600,
  "actuators": {
    "relay_1": "ON"
  }
}
```

O ESP32 aplica o estado dos atuadores e retoma o ciclo normal de envio de dados.

---

### Passo 10 — Consultar histórico de leituras

**`GET {{base_url}}/api/v1/devices/{{device_id}}/readings?start=2026-05-01T00:00:00&end=2026-05-04T23:59:59`**

Formato ISO-8601. Retorna todas as medições do período:

```json
[
  {
    "timestamp": "2026-05-04T14:30:00",
    "data": {
      "temperature": 23.5,
      "humidity": 68.2,
      "soil_moisture": 45.0
    }
  }
]
```

---

## Parte 3 — Outros endpoints disponíveis

### Buscar device por ID
**`GET {{base_url}}/api/v1/devices/{{device_id}}`**

### Buscar manifest do device (hardware registrado)
**`GET {{base_url}}/api/v1/devices/{{device_id}}/manifest`**

Retorna o JSONB enviado pelo ESP32 no último `/hw/register`:
```json
{
  "hardware_id": "AA:BB:CC:DD:EE:FF",
  "model": "ESP32-WROOM-32",
  "components": [
    {"type": "sensor", "name": "DHT22", "pin": 4},
    {"type": "actuator", "name": "relay_1", "pin": 5}
  ]
}
```

### Atualizar projeto
**`PUT {{base_url}}/api/v1/projects/{{project_id}}`**
```json
{ "title": "Novo título", "description": "Nova descrição" }
```

### Remover projeto
**`DELETE {{base_url}}/api/v1/projects/{{project_id}}`** → `204 No Content`

Devices vinculados perdem o `project_id` (SET NULL — não são deletados).

---

## Parte 4 — Test Scenario (fluxo automatizado)

No APIdog, crie um **Test Scenario** com as etapas na sequência abaixo. Cada etapa usa as variáveis de environment capturadas pelos scripts anteriores:

```
1.  POST /auth/register      → captura api_token
2.  POST /auth/login         → captura access_token + refresh_token
3.  POST /projects           → captura project_id
4.  POST /hw/register        → cria device no banco
5.  GET  /devices            → captura device_id
6.  PATCH /devices/{id}      → vincula device ao projeto + nickname
7.  POST /hw/data            → envia leituras (simula ESP32)
8.  POST /devices/{id}/command → envia comando ON para relay_1
9.  POST /hw/data            → ESP32 detecta new_config: true
10. GET  /hw/config          → ESP32 busca nova config com relay_1: ON
11. GET  /devices/{id}/readings → web app consulta histórico
```

Execute com **Run All** e verifique que todos os passos retornam `2xx`.

---

## Parte 5 — Referência rápida

### Códigos de status usados

| Código | Significado |
|---|---|
| `200` | OK — leitura ou atualização |
| `201` | Created — recurso criado |
| `204` | No Content — deletado com sucesso |
| `400` | Bad Request — validação falhou ou domínio não permitido |
| `401` | Unauthorized — token ausente ou inválido |
| `403` | Forbidden — autenticado mas não é owner do recurso |
| `404` | Not Found — recurso não existe |

### Formato de erro (`400` / `401` / `403`)

```json
{
  "status": 400,
  "message": "Validation failed",
  "errors": ["password: size must be between 8 and 2147483647"]
}
```

### Resumo de autenticação por grupo

| Grupo | Rota | Auth |
|---|---|---|
| Auth | `/api/v1/auth/*` | Nenhuma — público |
| Projects | `/api/v1/projects/*` | JWT Bearer |
| Devices | `/api/v1/devices/*` | JWT Bearer |
| Hardware (ESP32) | `/api/v1/hw/*` | X-Agro-Token |

---

## Troubleshooting

| Problema | Causa provável | Solução |
|---|---|---|
| `401` em endpoints JWT | `access_token` expirou (15 min) | Execute novamente o Passo 2 (login) |
| `400 - Email domain not allowed` | Domínio do e-mail não cadastrado | Use `@ufmg.br`, `@usp.br` ou `@gmail.com` |
| `404` em `/hw/data` | Device não existe no banco | Execute o Passo 4 (`/hw/register`) primeiro |
| `403` em devices/projects | Usuário não é owner do recurso | Use o mesmo usuário que criou o recurso |
| `new_config` nunca fica `true` | Nenhum comando foi enviado | Execute o Passo 8 antes de testar o Passo 9 |
| Variável `{{device_id}}` vazia | Script do Passo 5 não rodou | Execute GET /devices e verifique o script |
