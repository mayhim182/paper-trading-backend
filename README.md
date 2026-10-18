# Paper Trade API (backend)

Java 21 + Spring Boot 3.x REST API for the Paper Trade admin platform.

## Prerequisites

- JDK 21
- Maven 3.9+ recommended
- PostgreSQL 16+ (local via Docker Compose or **Podman**)

## Database (PostgreSQL)

Start Postgres from this `backend/` directory.

**Docker:**

```bash
docker compose up -d
```

**Podman** (Compose file is compatible; use Podman’s compose subcommand):

```bash
podman machine start    # macOS/Windows: if the Podman VM is not running
podman compose up -d
```

If `podman compose` is unavailable, use the equivalent run command:

```bash
podman volume create paper_trade_pg_data
podman run -d --replace --name paper-trade-postgres \
  -e POSTGRES_DB=papertrade \
  -e POSTGRES_USER=papertrade \
  -e POSTGRES_PASSWORD=papertrade \
  -p 5433:5432 \
  -v paper_trade_pg_data:/var/lib/postgresql/data \
  docker.io/library/postgres:16-alpine
```

**Port note:** Compose maps **host `5433`** → container `5432` so the app does not hit a separate Postgres already running on your Mac at `5432`. Override with `POSTGRES_PORT` if needed.

Stop/remove:

```bash
podman compose down
# or: podman stop paper-trade-postgres && podman rm paper-trade-postgres
```

Connection defaults (override with env vars `POSTGRES_*`):

| Setting  | Default      |
|----------|--------------|
| Host     | `localhost`  |
| Port     | `5433` on host → `5432` in container (see note below) |
| Database | `papertrade` |
| User     | `papertrade` |
| Password | `papertrade` |

Schema is applied by **Flyway** (`src/main/resources/db/migration/V1__init_schema.sql`), matching the product tables: `users`, `user_profile`, `user_purse`, `asset`, `user_holding`, `transactions`, `purse_import`, `trade_import`.  
`user_purse` includes `purse_entry_id` as a surrogate primary key for the ledger rows (all other columns match the spec).

JPA uses `ddl-auto: validate` against PostgreSQL.

## Run

```bash
mvn -s maven-settings-central.xml spring-boot:run
```

Default dev admin (`PAPER_TRADE_ADMIN_PASSWORD` optional):

- Username: `admin`
- Password: `changeme`

Set a strong JWT secret in production:

```bash
export PAPER_TRADE_JWT_SECRET="$(openssl rand -base64 48)"
```

### Auth (JWT + RBAC)

| Method | Path | Access |
|--------|------|--------|
| POST | `/auth/login` | Public — returns `accessToken` (Bearer JWT) |
| POST | `/auth/logout` | Requires `Authorization: Bearer` — revokes JWT (204) |

Protected routes require header: `Authorization: Bearer <token>`.

Roles: `USER`, `ADMIN`. `@PreAuthorize` is enabled for future admin APIs.

### Users (admin)

| Method | Path | Description |
|--------|------|-------------|
| GET | `/users` | List users (id, username, role, profile status) |

### Purse (per user)

| Method | Path | Description |
|--------|------|-------------|
| GET | `/users/{userId}/purse` | Current balance summary |
| GET | `/users/{userId}/purse/transactions` | Full ledger (oldest first) |

### Purse import (async)

| Method | Path | Description |
|--------|------|-------------|
| POST | `/users/purse/import` | `multipart/form-data` field `file` (CSV) → **202** `QUEUED` |
| GET | `/users/purse/imports/{importId}` | Poll status / results |

CSV columns: `username` or `user_id`, `transaction_type` (`CASH_IN` / `CASH_OUT`), `amount`, optional `comment`.

A scheduled poller claims `QUEUED` jobs (PostgreSQL `SKIP LOCKED`), processes rows, and sets `COMPLETED` / `PARTIAL` / `FAILED`.

## Stack

- Spring Web, Spring Security (JWT), Spring Data JPA
- PostgreSQL + Flyway
- Tests use in-memory H2 (PostgreSQL mode)
