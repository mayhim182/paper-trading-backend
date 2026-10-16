# Paper Trade API (backend)

Java 21 + Spring Boot 3.x REST API for the Paper Trade admin platform.

## Prerequisites

- JDK 21
- Maven 3.9+ recommended
- PostgreSQL 16+ (local via Docker Compose)

## Database (PostgreSQL)

Start Postgres:

```bash
docker compose up -d
```

Connection defaults (override with env vars `POSTGRES_*`):

| Setting  | Default      |
|----------|--------------|
| Host     | `localhost`  |
| Port     | `5432`       |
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
| POST | `/auth/logout` | Public — client discards token (204) |

Protected routes require header: `Authorization: Bearer <token>`.

Roles: `USER`, `ADMIN`. `@PreAuthorize` is enabled for future admin APIs.

## Stack

- Spring Web, Spring Security (JWT), Spring Data JPA
- PostgreSQL + Flyway
- Tests use in-memory H2 (PostgreSQL mode)
