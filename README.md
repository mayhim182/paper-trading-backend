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

**Port note:** Compose maps **host `5433`** → container `5432`. Override with `POSTGRES_PORT` if needed.

## Run

```bash
mvn -s maven-settings-central.xml spring-boot:run
```

Default dev admin (`PAPER_TRADE_ADMIN_PASSWORD` optional):

- Username: `admin`
- Password: `changeme`

## API surface (admin JWT unless noted)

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
| POST | `/auth/login` | Public — returns `accessToken` |
| POST | `/auth/logout` | Revokes JWT (204) |

### Users

| Method | Path | Description |
|--------|------|-------------|
| GET | `/users` | Paginated list (`page`, `size`, `filter[...]`, `sort`) |
| GET | `/users/{userId}` | User + profile detail |
| POST | `/users` | Create user (onboard) |
| POST | `/users/register` | Alias for create |
| PUT | `/users/{userId}` | Full profile replace |
| PATCH | `/users/{userId}` | Partial update |
| GET | `/users/{userId}/holdings` | Current holdings |

### Purse

| Method | Path | Description |
|--------|------|-------------|
| GET | `/users/{userId}/purse` | Balance summary |
| GET | `/users/{userId}/purse/transactions` | Ledger (oldest first) |
| POST | `/users/purse/import` | CSV upload → **202** `QUEUED` |
| GET | `/users/purse/imports` | Import history (paginated) |
| GET | `/users/purse/imports/{importId}` | Import status / row results |

### Trades

| Method | Path | Description |
|--------|------|-------------|
| GET | `/users/trades` | Global trade list (paginated) |
| GET | `/users/{userId}/trades` | Per-user trades |
| POST | `/users/{userId}/trades` | Single BUY/SELL |
| POST | `/users/trades/import` | CSV bulk import (sync, stores result) |
| GET | `/users/trades/imports/{importId}` | Trade import result |

Trade CSV columns: `username` or `user_id`, `asset_id`, `side` (`BUY`/`SELL`), `quantity`, `transaction_amount` (or `unit_price` × quantity), optional `timestamp`.

### Assets

| Method | Path | Description |
|--------|------|-------------|
| GET | `/assets` | List scrips |
| GET | `/assets/{assetId}` | Detail |
| POST | `/assets/sync` | Body `{ "assetNames": ["RELIANCE", ...] }` — upsert by name |
| POST | `/assets/corporate-actions` | Stock split style ratio on all holdings for an asset |

### Reports & leaderboard

| Method | Path | Description |
|--------|------|-------------|
| GET | `/users/{userId}/reports/purse` | Query `from`, `to` (ISO-8601) |
| GET | `/users/{userId}/reports/transactions` | Trade report for window |
| GET | `/users/{userId}/reports/holdings` | Holdings snapshot |
| GET | `/reports/leaderboard` | Rank traders by purse balance (`page`, `size`) |

## Stack

- Spring Web, Spring Security (JWT), Spring Data JPA
- PostgreSQL + Flyway
- Tests use in-memory H2 (PostgreSQL mode)
