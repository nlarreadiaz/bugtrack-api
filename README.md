# BugTrack API

[![CI](https://github.com/nlarreadiaz/bugtrack-api/actions/workflows/ci.yml/badge.svg)](https://github.com/nlarreadiaz/bugtrack-api/actions/workflows/ci.yml)

A small Jira-like bug tracker, built as a REST API with Java and Spring Boot.

- **Visitors** report bugs without an account and see the public board.
- **The administrator** logs in, reviews each report and moves it through its life cycle.
- **StoryTest AI**, a QA agent, creates bugs with its own API key.

Reports from visitors are not public until the administrator approves them. Bugs from StoryTest AI go straight to the board.

You can see it working in the live board of [nlarrea.dev](https://nlarrea.dev/#board).

**Built with:** Java 21, Spring Boot 4.2, Spring Security, Spring Data JPA, PostgreSQL 18, Flyway, Docker, JUnit, Mockito, RestAssured, Testcontainers, Swagger and GitHub Actions.

## Quick start

You only need [Docker](https://docs.docker.com/get-started/get-docker/) and Git.

```bash
git clone https://github.com/nlarreadiaz/bugtrack-api.git
cd bugtrack-api
cp .env.example .env
docker compose up
```

When the log says `Started BugtrackApplication`, open <http://localhost:8080/swagger-ui.html>.

The example values in `.env` are enough to try the API on your computer. Change every password and key before using it anywhere else.

| Problem | Solution |
|---|---|
| Port 8080 or 5432 is already in use | Change `APP_PORT` or `POSTGRES_PORT` in `.env` |
| You changed `POSTGRES_PASSWORD` after the first start | `docker compose down -v`. **This deletes all the bugs** |
| A value in `.env` contains `$` | Use a value without `$`: Docker Compose treats it as a variable |

`Ctrl+C` stops the API. The data stays in a Docker volume.

### Use it from Swagger

1. Open `POST /auth/login`, click **Try it out** and send `ADMIN_USERNAME` and `ADMIN_PASSWORD` from your `.env`.
2. Copy the `token` from the response.
3. Click **Authorize** and paste it in `adminToken`. To create bugs as StoryTest AI, paste `STORYTEST_API_KEY` in `storyTestApiKey`.

## How it works

```mermaid
flowchart LR
    visitor([Visitor])
    admin([Administrator])
    agent([StoryTest AI])

    subgraph api [BugTrack API]
        security[Spring Security] --> controller[Controllers and DTOs]
        controller --> service[Services]
        service --> repository[Repositories]
    end

    visitor -- no account --> security
    admin -- JWT --> security
    agent -- API key --> security
    repository --> db[(PostgreSQL)]
```

Controllers only handle HTTP, services hold the rules and repositories talk to the database. Flyway creates the tables. Entities never leave the service: the API always answers with DTOs.

### Endpoints

| Method | Route | Who | What it does |
|---|---|---|---|
| `POST` | `/auth/login` | Anyone | Returns a token that lasts one hour |
| `POST` | `/public/reports` | Anyone | Reports a bug. 5 per hour and visitor |
| `GET` | `/public/board` | Anyone | Lists approved bugs |
| `GET` | `/bugs` | Administrator | Lists all bugs, with filters and pages |
| `PATCH` | `/bugs/{id}` | Administrator | Changes the status of a bug |
| `POST` | `/bugs` | StoryTest AI | Creates a bug with origin `STORYTEST_AI` |

### Life cycle of a bug

```mermaid
stateDiagram-v2
    [*] --> PENDING_REVIEW: visitor
    [*] --> OPEN: StoryTest AI
    PENDING_REVIEW --> OPEN
    PENDING_REVIEW --> REJECTED
    OPEN --> IN_PROGRESS
    OPEN --> REJECTED
    IN_PROGRESS --> RESOLVED
    IN_PROGRESS --> OPEN
    RESOLVED --> OPEN
    REJECTED --> [*]
```

Any other change returns `409 Conflict`. Bugs in `PENDING_REVIEW` or `REJECTED` are never shown on the public board.

## Examples

Report a bug:

```bash
curl http://localhost:8080/public/reports \
  -H "Content-Type: application/json" \
  -d '{"title": "The export button does nothing", "description": "No file is downloaded", "priority": "HIGH"}'
```

```json
{
  "id": 1,
  "title": "The export button does nothing",
  "description": "No file is downloaded",
  "priority": "HIGH",
  "origin": "WEB",
  "status": "PENDING_REVIEW",
  "createdAt": "2027-01-01T12:00:00.123456Z",
  "updatedAt": "2027-01-01T12:00:00.123456Z"
}
```

Log in as administrator, then save the token from the response:

```bash
curl http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "admin", "password": "change-me"}'

TOKEN=paste-the-token-here
```

Find the reports waiting for review. `status`, `priority`, `origin`, `page` and `size` are optional:

```bash
curl "http://localhost:8080/bugs?status=PENDING_REVIEW&priority=HIGH&page=0&size=20" \
  -H "Authorization: Bearer $TOKEN"
```

Approve a bug:

```bash
curl -X PATCH http://localhost:8080/bugs/1 \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"status": "OPEN"}'
```

See the public board:

```bash
curl http://localhost:8080/public/board
```

Create a bug as StoryTest AI:

```bash
curl http://localhost:8080/bugs \
  -H "X-API-Key: change-me-to-a-long-random-value-for-storytest" \
  -H "Content-Type: application/json" \
  -d '{"title": "Login accepts an empty password", "description": "Found by an automatic test", "priority": "CRITICAL"}'
```

### Errors

Every error has the same JSON format, [Problem Details (RFC 9457)](https://www.rfc-editor.org/rfc/rfc9457):

```json
{
  "status": 400,
  "title": "Bad Request",
  "detail": "Validation failed",
  "errors": {
    "title": "must not be blank"
  }
}
```

| Code | Meaning |
|---|---|
| `400` | Invalid data. `errors` names each invalid field |
| `401` | The credentials are missing or wrong |
| `403` | The credentials are valid, but not for this action |
| `404` | The bug does not exist |
| `409` | This status change is not allowed |
| `429` | Too many reports. `Retry-After` says how many seconds to wait |

## Security

- Passwords and keys come from environment variables. `.env` is not in Git, and the API does not start if a value is missing.
- The administrator's password is checked against a BCrypt hash.
- Tokens are signed with HS256 and expire after one hour.
- Any route that is not listed in `SecurityConfig` is closed.
- Browsers only let pages of [nlarrea.dev](https://nlarrea.dev) call `/public/**` (CORS). Set `WEB_ORIGIN` to use another website.

## Publish it online

The API runs on a home server with Ubuntu, behind [Cloudflare Tunnel](https://developers.cloudflare.com/cloudflare-one/networks/connectors/cloudflare-tunnel/). The tunnel connects from the inside, so the router needs no open ports.

1. Create a tunnel in the Cloudflare dashboard and point its public hostname to `http://app:8080`.
2. In `.env`, set your own passwords and keys, and copy the token of the tunnel to `TUNNEL_TOKEN`.
3. Start the API, the database and the tunnel:

```bash
docker compose -f compose.yaml -f compose.online.yaml up --build --detach --wait
```

Behind the tunnel every request comes from the same IP, so `compose.online.yaml` tells the API to read the real one from the `CF-Connecting-IP` header.

## Development and tests

You need Java 21 and Docker. Maven is included.

```bash
docker compose up -d db    # only PostgreSQL
./mvnw spring-boot:run     # the API
./mvnw test                # all the tests
```

- **Unit tests** check the services and the rules with JUnit and Mockito.
- **Web tests** check the controllers and the security rules without a database.
- **API tests** send real HTTP requests with RestAssured to the whole application, with a real PostgreSQL started by Testcontainers.

On every push, GitHub Actions runs all the tests and starts the API with Docker Compose from a clean copy.

## Roadmap

- Let StoryTest AI send the bugs it finds.
- Share the report limit between several instances of the API.
- Limit failed login attempts.
- Add pages to the public board.
