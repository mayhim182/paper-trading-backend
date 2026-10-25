# Paper Trade — Product & Technical Requirements

**Version:** 0.1 (draft)  
**Audience:** Engineering, product, client stakeholders  
**Stack (planned):** Java 21, Spring Boot 3.x, Spring Security, Angular  

---

## 1. Executive summary

Paper Trade is an **admin-operated** web application for **simulated (paper) trading** of financial assets. For the soft launch, **assets are stocks**; the model should allow commodities and other asset classes later.

End users **do not use the product**. They communicate trade intent to admins offline (phone, WhatsApp, etc.). Admins use the UI to onboard users, manage purse (cash) balances, execute trades on users’ behalf, run reports, view leaderboards, and maintain the asset catalog (including corporate actions and sync from external sources).

---

## 2. Goals and success criteria

| Goal | Success signal |
|------|----------------|
| Accurate ledger of cash and holdings per user | Reports reconcile with purse and trade history |
| Fast operational workflows for admins | Bulk purse/trade import; low-latency dashboards |
| Fair performance comparison | Leaderboard with time filters and multiple sort keys |
| Auditable changes | Who initiated purse changes; import result artifacts |

---

## 3. Roles and access control

### 3.1 Roles

| Role | Description |
|------|-------------|
| **USER** | Represents a paper-trading client in the system. **No application access** in soft-launch scope. |
| **ADMIN** | Full system access; all user-facing operations are performed by admins (including on behalf of users). |

### 3.2 Authentication & authorization

- **Authentication:** Login/logout for admins (and future users if scope expands).
- **Authorization:** **RBAC** — endpoints and UI routes gated by role.
- Soft launch: only **ADMIN** needs interactive access; USER records exist for data ownership and reporting.

### 3.3 User lifecycle status (application enum)

`active` | `inactive` | `archived`

- **Active:** Trades and purse updates allowed (subject to business rules).
- **Inactive:** Typically no new trades; clarify whether purse adjustments are still allowed.
- **Archived:** Read-only for reporting; no mutations (recommended convention).

---

## 4. Scope

### 4.1 In scope (functional)

1. Create and update users via UI.  
2. Bulk purse update via file upload (xlsx/xls/csv).  
3. User- and duration-scoped reports: holdings, transactions, purse.  
4. Bulk BUY/SELL on behalf of users via file upload.  
5. List available scrips (**backend**; UI may consume `GET /assets`).  
6. Leaderboard: paginated, sortable, filterable, exportable.  
7. User detail view: profile + holdings (holding-statement style).  
8. Corporate actions: split/bonus (and broader “assets refresh” — addition, delisting, split, bonus).  
9. Asset sync from public REST API (admin-triggered).

### 4.2 Explicitly out of scope

- Any channel for **users to submit trades** inside the product.  
- Real-money settlement, broker integration, or regulatory trading workflows.  
- User self-service login for trading (unless added in a later phase).

### 4.3 Non-functional requirements

- **Very low latency** on dashboards and report pages (favor read-optimized queries, caching of market prices where appropriate, pagination on heavy lists).  
- Secure credential storage, least-privilege RBAC, audit fields on financial mutations.

---

## 5. Domain concepts

### 5.1 Purse (cash ledger)

Each user has a **purse** represented as an append-only (or event-sourced style) **transaction log**:

- Cash **in** / **out** (admin adjustments via UI or bulk import).  
- Cash **debited** when admin records a **BUY** (typically `quantity × price` plus fees if any — fees TBD).  
- Cash **credited** when admin records a **SELL**.

Each row should carry: `user_id`, `initiator_id` (admin), `transaction_id`, `transaction_type`, `amount`, `balance` (running balance after row), `comment`, `status`, `updated_at`.

### 5.2 Holdings

Per `(user_id, asset_id)`:

- `quantity`  
- `purchase_amount` (see §6.1 — cost basis semantics)  
- `updated_at`

### 5.3 Trades (asset transactions)

Immutable trade records:

- `transaction_id`, `user_id`, `asset_id`, `transaction_type` (BUY/SELL), `quantity`, `transaction_amount`, `timestamp`

Bulk import and single UI submission should produce the same underlying records and purse/holding side effects.

### 5.4 Assets

Master list: `asset_id`, `asset_name` (extend with symbol, exchange, ISIN, status active/delisted when “assets refresh” is implemented).

**Scrips listing** is populated/synced from a **public market data REST API** (provider TBD). Admin can trigger `POST /assets/sync`.

### 5.5 Corporate actions

Admin notifies the system via `POST /assets/corporate-actions` (split, bonus, demerger, merge — API name suggests general corporate actions).

Effects (to be specified per action type):

- **Split:** Adjust `quantity` and cost basis per share so total invested logic stays consistent.  
- **Bonus:** Increase `quantity` with defined cost allocation rules.  
- **Delisting / refresh:** Mark asset inactive; holdings remain for historical reports.

### 5.6 Import jobs

- **Purse import:** `Purse Import` stores `import_id`, `result_json` (per-row success/failure).  
- **Trade import:** `Trade Import` stores `import_id`, `result_json`.

Admins poll `GET .../imports/{importId}` for outcomes.

---

## 6. Reporting and P&L (clarifications & recommended model)

### 6.1 Open question: P&L per asset

**Recommended holding-statement fields per asset line:**

| Field | Definition |
|-------|------------|
| Quantity | Current units held |
| Invested amount | **Cost basis** for remaining quantity (see averaging below) |
| Current amount | `quantity × latest_mark_price` from synced market data |
| P&L (absolute) | `current_amount − invested_amount` |
| P&L (%) | `P&L / invested_amount` (guard divide-by-zero) |

**Cost basis on BUY:** Increase invested amount by trade consideration (and optionally fees).  
**SELL:** Reduce quantity and invested amount using **average cost** (default) or FIFO — **client must confirm**; average cost is simpler for bulk ops.

### 6.2 Open question: Current value if admin enters cost at trade time

Trades capture **execution price** (`transaction_amount` / `quantity` = unit price at trade).  
**Current value** for reports should **not** rely on admin re-entry at report time; it should use:

1. **Latest price** from the asset sync API (preferred), or  
2. **Stale price** with `as_of` timestamp shown on UI if sync fails.

Admin-entered price at trade time = **historical execution**; market sync = **mark-to-market** for dashboards and holding statement “current amount”.

### 6.3 Transaction statement (duration-scoped)

Within `[start, end]` or **lifetime**:

- All purse **cash-ins** and **cash-outs**  
- Amount **deducted** by buys (links to trade/purse entries)  
- Amount **added** by sells  
- Optional: opening/closing purse balance for the window  

### 6.4 Purse statement

All purse ledger rows for the user in the window (cash movements only, with running balance).

### 6.5 NET PNL of holdings

Sum of per-asset P&L (absolute) at report time, optionally plus realized P&L from sells in period — **confirm** whether leaderboard uses **unrealized only** or **realized + unrealized**.

### 6.6 Leaderboard (open question: rank parameters)

**Specified sorts:**

- Absolute profit amount  
- Percentage profit  
- Invested amount  
- Current amount  

**Specified filters:**

- Date range  
- PNL amount (e.g. min/max threshold)  

**Pagination:** Required on API and UI.

**Export:** xlsx/xls/csv with same columns as list view.

**Time framing:** Metrics should be computable for a **duration** or **lifetime** (define whether duration affects only realized P&L and cash flows, or also “invested at point in time” — typically **snapshot as of end date** for holdings-based metrics).

---

## 7. Bulk file formats (open question — proposed)

### 7.1 Purse bulk update

**Intent:** Apply many purse adjustments in one upload.

**Proposed CSV columns:**

| Column | Required | Description |
|--------|----------|-------------|
| `user_id` or `username` | Yes | Target user |
| `amount` | Yes | Signed or unsigned with type column |
| `transaction_type` | Yes | e.g. `CASH_IN`, `CASH_OUT` (align with enum) |
| `comment` | No | Audit note |

**Alternative:** `new_balance` per user (absolute set) — **heavier audit risk**; prefer delta rows unless client requires balance replacement.

Processing: validate user exists and is active; write purse rows; store aggregate `result_json` with row-level errors.

### 7.2 Trade bulk import

**Proposed CSV columns:**

| Column | Required | Description |
|--------|----------|-------------|
| `user_id` or `username` | Yes | |
| `asset_id` or `symbol` | Yes | Resolve against `Asset` |
| `side` | Yes | `BUY` / `SELL` |
| `quantity` | Yes | |
| `price_per_asset` | Yes | Per-unit price (not line total); `transaction_amount` and `unit_price` are rejected |
| `timestamp` | No | Default to import time if omitted |

Validation: sufficient purse balance on BUY; sufficient quantity on SELL; user active.

---

## 8. Functional requirements (consolidated checklist)

| ID | Requirement | Primary actor |
|----|-------------|---------------|
| FR-1 | Create user via UI | Admin |
| FR-2 | Update user (profile, status) via UI | Admin |
| FR-3 | Bulk purse update via file upload | Admin |
| FR-4 | Reports: transaction, holding, purse (user + duration) | Admin |
| FR-5 | Bulk BUY/SELL via file upload | Admin |
| FR-6 | List all available scrips (backend; expose via API) | System / Admin UI |
| FR-7 | Leaderboard: paginate, sort, filter, export | Admin |
| FR-8 | User detail: profile + holdings view | Admin |
| FR-9 | Record corporate actions (split/bonus/…) | Admin |
| FR-10 | Assets refresh: sync, delist, corporate actions | Admin |

**Client soft-launch narrative** also includes single-trade submission via UI (not only bulk); treat as **FR-5a** admin UI form for one trade — same backend as import row.

---

## 9. Data model (as specified + notes)

### 9.1 Tables

**User**

| Column | Notes |
|--------|--------|
| user_id | PK |
| username | Unique; login if USER ever gets access |
| password | Hashed |
| role | USER \| ADMIN |
| onboarded_by | Admin user_id |
| onboarding_date | |

**User Profile**

| Column | Notes |
|--------|--------|
| user_id | FK |
| first_name, last_name, date_of_birth, contact_number, email | |
| status | active \| inactive \| archived |

**User Purse**

Ledger line items (see §5.1).

**Asset**

| asset_id | asset_name | (+ recommended: symbol, exchange, last_price, price_updated_at, status) |

**User Holding**

Composite uniqueness recommended: `(user_id, asset_id)`.

**Transaction**

Trade history (see §5.3).

**Purse Import / Trade Import**

`import_id`, `result_json` (+ recommended: `uploaded_by`, `created_at`, `file_name`).

### 9.2 Gaps to resolve in implementation

- Password on **User** vs profile-only for USER role (users may never log in).  
- `status` on purse rows — meaning (pending vs posted).  
- Link between **Transaction** and purse debit/credit rows (shared `transaction_id` recommended).  
- Admin account seeding and `onboarded_by` for admins.

---

## 10. API surface (summary)

### Authentication

| Method | Path | Description |
|--------|------|-------------|
| POST | `/auth/login` | |
| POST | `/auth/logout` | |

### Users

| Method | Path | Description |
|--------|------|-------------|
| POST | `/users/register` | Create user (admin) |
| GET | `/users` | List users |
| GET | `/users/{userId}` | Detail |
| PUT | `/users/{userId}` | Full update |
| PATCH | `/users/{userId}` | Partial update (e.g. status) |
| GET | `/users/{userId}/trades` | Trade history |
| GET | `/users/{userId}/holdings` | Current holdings |

### Purse

| Method | Path | Description |
|--------|------|-------------|
| GET | `/users/{userId}/purse` | Summary (e.g. current balance) |
| GET | `/users/{userId}/purse/transactions` | Ledger |
| POST | `/users/purse/import` | Bulk upload |
| GET | `/users/purse/imports/{importId}` | Import status/result |

### Trades

| Method | Path | Description |
|--------|------|-------------|
| GET | `/users/trades` | Global trade list (admin) |
| GET | `/users/{userId}/trades` | Per user |
| POST | `/users/trades/import` | Bulk upload |
| GET | `/users/trades/imports/{importId}` | Import status/result |

*Consider adding `POST /users/{userId}/trades` for single UI trade submission.*

### Assets

| Method | Path | Description |
|--------|------|-------------|
| GET | `/assets` | List scrips |
| GET | `/assets/{assetId}` | Detail |
| POST | `/assets/sync` | Pull from external API |
| POST | `/assets/corporate-actions` | Split, bonus, etc. |

### Reports

| Method | Path | Description |
|--------|------|-------------|
| GET | `/users/{userId}/reports/holdings` | Holding statement |
| GET | `/users/{userId}/reports/transactions` | Transaction statement |
| GET | `/users/{userId}/reports/purse` | Purse statement |
| GET | `/reports/leaderboard` | Aggregated performance |

**Common query params (reports & leaderboard):** `from`, `to` (optional for lifetime), pagination `page`, `size`, sort fields as specified for leaderboard.

---

## 11. Suggested system architecture

```mermaid
flowchart LR
  subgraph client [Angular Admin UI]
    UI[Admin SPA]
  end
  subgraph backend [Spring Boot API]
    API[REST Controllers]
    SEC[Spring Security RBAC]
    DOM[Domain Services]
    REP[Report / Leaderboard Queries]
  end
  subgraph data [Persistence]
    DB[(Relational DB)]
  end
  subgraph external [External]
    MKT[Market Data REST API]
  end
  UI --> API
  API --> SEC --> DOM --> DB
  REP --> DB
  DOM --> MKT
```

**Repositories (recommended):**

- `paper-trade-api` — Spring Boot monolith or modular monolith for soft launch.  
- `paper-trade-ui` — Angular admin application.  

**Cross-cutting:** JWT or session-based auth; role claims; global exception handling; validation on imports; idempotent import optional (import_id).

---

## 12. Admin UI (screen map)

| Screen | Capabilities |
|--------|----------------|
| Login | Admin authentication |
| Users list | Search, filter by status, create user |
| User detail | Profile, status change, holdings snapshot, links to reports |
| User create/edit | Form for User + User Profile |
| Purse | Ledger view; upload purse file; import history |
| Trades | Per-user or global list; single trade form; bulk upload; import history |
| Assets | List scrips; trigger sync; corporate actions |
| Reports | Date range; holdings / transactions / purse tabs or separate routes |
| Leaderboard | Filters, sort, pagination, export |

---

## 13. Open questions for client sign-off

| # | Topic | Recommendation |
|---|--------|----------------|
| 1 | P&L per asset | Unrealized MTM per §6.1; confirm cost basis method (average vs FIFO) |
| 2 | Current value source | Market sync API; show `price_as_of` on reports |
| 3 | Leaderboard ranking | Support all four sorts; define formula for % when invested = 0 |
| 4 | Purse CSV format | Delta rows with `user_id`, `transaction_type`, `amount` (§7.1) |
| 5 | Fees, taxes, currency | Single currency for soft launch? |
| 6 | Inactive users | Block trades only or block purse too? |
| 7 | Realized P&L | Include in transaction report and leaderboard or holdings-only? |
| 8 | Market data provider | Which REST API (NSE/BSE, third-party)? Rate limits and caching |
| 9 | Demerger/merge | Full rules or phase 2 after split/bonus? |
| 10 | `POST /users/register` vs admin-only create | Naming; restrict to ADMIN role |

---

## 14. Action items (from project plan)

| Owner | Task |
|-------|------|
| Mayank | Git environment (multiple accounts) |
| Mayank | Java 21 + Spring Boot 3.x repo + Spring Security |
| Mayank | Angular repo |

**Suggested next engineering steps after repos exist:**

1. DB migrations for core tables + enums.  
2. Auth + ADMIN-only guards.  
3. User CRUD + status.  
4. Purse ledger + import.  
5. Asset sync stub + holdings/trade execution.  
6. Reports and leaderboard read models.  
7. Corporate actions v1 (split/bonus).  

---

## 15. Glossary

| Term | Meaning |
|------|---------|
| Paper trading | Simulated trading with virtual purse; no real settlement |
| Purse | User’s virtual cash balance and cash ledger |
| Scrip / asset | Tradable instrument (stock in v1) |
| Holding statement | Snapshot of positions with quantity, cost, market value, P&L |
| Corporate action | Split, bonus, etc. affecting quantity or cost basis |

---

## Document history

| Date | Change |
|------|--------|
| 2026-10-11 | Initial consolidation from client brief, API list, and DB sketch |
