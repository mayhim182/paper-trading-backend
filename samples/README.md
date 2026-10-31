# Sample asset import

Use `asset-import-sample.csv`, `asset-import-sample.xls`, or `asset-import-sample.xlsx` against `POST /assets/import` (admin JWT). Processing is async; poll `GET /assets/imports/{importId}`.

To edit the real catalog instead, download it with `GET /assets/export?format=xlsx` (or `format=csv`): it returns every asset in this exact column layout, so you can change prices/status and upload the same file back. Re-uploading stamps every price in the file with the upload time.

Required columns (header names are case-insensitive for Excel; CSV uses exact names):

| Column | Required | Values |
|--------|----------|--------|
| `asset_identifier_symbol` | Yes | Unique symbol (e.g. `INFY`) |
| `asset_name` | Yes for **new** rows | Display name |
| `asset_type` | Yes for **new** rows | `EQUITY`, `FUTURE`, `OPTION` |
| `status` | No on **create** (defaults `ACTIVE`) | `ACTIVE`, `INACTIVE` |
| `asset_price` | No (optional column; blank cell = no price) | Positive number, up to 4 decimals |

**Updates:** If the symbol already exists, only `status` and/or `asset_price` are applied (other columns are ignored); at least one of the two must be present. Setting a price also stamps `priceUpdatedAt` with the import time, which is what unrealised P&L is "as of".

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"changeme"}' | jq -r .accessToken)

curl -s -X POST http://localhost:8080/assets/import \
  -H "Authorization: Bearer $TOKEN" \
  -F file=@asset-import-sample.csv | jq .
```

---

# Sample purse import

## File formats

Use `purse-import-sample.csv` or `purse-import-sample.xlsx` (same columns; `.xls` also supported) against `POST /users/purse/import`.

Supported extensions: **CSV**, **XLS**, **XLSX** (first worksheet).

Columns:

| Column | Required | Values |
|--------|----------|--------|
| `username` or `user_id` | One of | Must match an existing user |
| `transaction_type` | Yes | `CASH_IN`, `CASH_OUT` |
| `amount` | Yes | Positive number |
| `comment` | No | Free text |

## Create test users (Postgres)

Import targets **`client_a`** and **`client_b`**. They must exist with **`user_profile.status = active`**.

Passwords below are BCrypt for `password` (dev only). Easier: create users via your future User API, or run SQL after replacing hashes.

**Option A — quick SQL (profiles only; add users via app when User API exists)**

For now, insert users with a known BCrypt hash of `password`:

```sql
-- Run in psql: postgresql://papertrade:papertrade@localhost:5433/papertrade
-- BCrypt hash for literal password "password" (strength 10)
INSERT INTO users (username, password, role, onboarding_date)
VALUES
  ('client_a', '$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW', 'USER', now()),
  ('client_b', '$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW', 'USER', now())
ON CONFLICT (username) DO NOTHING;

INSERT INTO user_profile (user_id, first_name, last_name, status)
SELECT user_id, 'Client', 'A', 'active' FROM users WHERE username = 'client_a'
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO user_profile (user_id, first_name, last_name, status)
SELECT user_id, 'Client', 'B', 'active' FROM users WHERE username = 'client_b'
ON CONFLICT (user_id) DO NOTHING;
```

**Option B — minimal CSV for admin-only DB**

If you have no `client_*` users yet, use a one-line file (will fail until you create the user):

```csv
username,transaction_type,amount,comment
client_a,CASH_IN,1000.00,Test
```

## Upload

```bash
cd backend/samples
TOKEN=$(curl -s -X POST http://localhost:8080/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"changeme"}' | jq -r .accessToken)

curl -s -X POST http://localhost:8080/users/purse/import \
  -H "Authorization: Bearer $TOKEN" \
  -F file=@purse-import-sample.csv | jq .

# Poll (replace IMPORT_ID)
curl -s "http://localhost:8080/users/purse/imports/IMPORT_ID" \
  -H "Authorization: Bearer $TOKEN" | jq .
```

Wait a few seconds for the background poller, or watch API logs.

## Verify ledger

```sql
SELECT u.username, p.transaction_type, p.amount, p.balance, p.comment, p.updated_at
FROM user_purse p
JOIN users u ON u.user_id = p.user_id
ORDER BY p.purse_entry_id;
```
