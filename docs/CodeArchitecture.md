# Code architecture & conventions

This document describes how we structure the **paper-trade-api** codebase and the standards we follow when adding or changing code.

**Base package:** `com.papertrade.api`

---

## Package structure

| Package | Purpose |
|---------|---------|
| `controller` | REST controllers. Thin layer: validate input (Jakarta where applicable), call services, return HTTP responses. No business logic. |
| `service` | Application / business logic, transactions, orchestration. |
| `model` | Shared API **request** and **response** types (records or classes) (e.g. `RegisterUserRequest`, `UserResponse`). |
| `domain` | JPA entities mapped to database tables. No API or HTTP concerns. |
| `repository` | Spring Data JPA repositories. |
| `enums` | Shared enumerations (`Role`, `UserStatus`, `FilterOperator`, etc.). |
| `exception` | Domain / application exceptions translated to HTTP by `web.ApiExceptionHandler`. |
| `config` | Spring `@Configuration`, `@ConfigurationProperties`, security filter chain setup. |
| `security` | Authentication, JWT, `UserDetails`, security helpers (`SecurityUtils`). |
| `constant` | Application-wide constants (e.g. API message strings). |
| `logging` | Structured audit / security logging (`SecurityAuditLog`, `UserAuditLog`). |
| `web` | Cross-cutting web concerns (`@RestControllerAdvice`, global exception handling). |
| `bootstrap` | Startup tasks (`ApplicationRunner`, seed data). |


### Supporting packages (example: user list)

Complex, feature-specific building blocks can sit in a subpackage:

```
user/
  query/                        # parsers, validators, JPA Specification builders
```

Keep **controllers** in `controller`, **services** in `service`, unless the team explicitly decides otherwise.

---

## Layering rules

1. **Controller → Service → Repository** (and Specifications / query helpers invoked from the service).
2. Controllers must **not** parse business rules, build queries, or access repositories directly.
3. **List/filter/sort** parsing and validation belong in the **service** layer (or dedicated components called only from services), not in controllers.
4. **Never** concatenate client-supplied field names into SQL. Use allow-listed fields (e.g. `UserListField`) and Criteria API / Specifications.
5. **Passwords and JWTs** are never logged. API error bodies do not expose stack traces or token contents.
6. Use **`@Transactional`** on service methods that write data; `readOnly = true` for read-only use cases where appropriate.

---

## API & HTTP conventions

- JSON request/response bodies.
- Validation: Jakarta Bean Validation on request `model` types (`@Valid` on controller parameters).
- Consistent error shape: `{ "message": "..." }` via `ApiExceptionHandler` and security entry points.
- Admin APIs require authenticated **ADMIN** (see `SecurityConfig`); public routes are explicit (`/auth/login`, `/error`, etc.).

---

## Configuration

- `application.properties` for defaults; environment-specific overrides via env vars (see `paper-trade.*` and datasource/JWT properties).
- Typed config: `config.PaperTradeProperties` with `@ConfigurationProperties(prefix = "paper-trade")`.

---

## Database

- Schema changes: Flyway migrations under `src/main/resources/db/migration/` (`V{n}__description.sql`).
- JPA `ddl-auto=validate` in production-like profiles; entities must match migrations.

---

## Logging

- Use SLF4J with **structured, event-style** messages where applicable, e.g. `event=user.onboarded userId=...`.
- **INFO**: successful business events (login, logout, user onboarded, list requested).
- **WARN**: rejected auth, registration conflicts, access denied.
- **DEBUG**: validation failures, JWT rejections (no token material).
- **ERROR**: unexpected failures (with stack trace server-side only).

---

## Tests

- Integration tests: `src/test/java/...` mirroring production packages (e.g. `controller.UserControllerIntegrationTest`).
- Test config: `src/test/resources/application.yml` (H2, Flyway off, test JWT/bootstrap passwords).

---

## Commit message format

Use a **type prefix** followed by a short description. Types we use:

| Prefix | When to use |
|--------|-------------|
| `new:` | New feature, endpoint, table, or capability. |
| `modify:` | Behavior change, refactor, or enhancement to existing functionality (non-bug). |
| `fix:` | Bug fix, regression, or incorrect behavior. |

**Examples:**

```
new: add admin user list API with filters and pagination
modify: move user list query parsing into UserService
fix: PostgreSQL error when sorting users by profile fields
```

Write the summary in **imperative mood**, lowercase after the prefix, no period at the end unless the team prefers otherwise.

---

## Adding a new admin API (checklist)

1. Request/response types in `model` (or feature `dto` if local only).
2. Service method in `service` or feature service package.
3. Controller method in `controller` (or feature `*Controller`).
4. Exceptions in `exception` + handler in `web.ApiExceptionHandler` if needed.
5. Audit log line in `logging` for important business events.
6. Flyway migration if schema changes.
7. Integration test for happy path and main error cases.
