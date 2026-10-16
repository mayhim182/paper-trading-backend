-- Paper Trade schema (PostgreSQL)

CREATE TABLE users (
    user_id         BIGSERIAL PRIMARY KEY,
    username        VARCHAR(255) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,
    role            VARCHAR(32)  NOT NULL,
    onboarded_by    BIGINT REFERENCES users (user_id),
    onboarding_date TIMESTAMPTZ
);

CREATE TABLE user_profile (
    user_id         BIGINT PRIMARY KEY REFERENCES users (user_id) ON DELETE CASCADE,
    first_name      VARCHAR(255),
    last_name       VARCHAR(255),
    date_of_birth   DATE,
    contact_number  VARCHAR(64),
    email           VARCHAR(255),
    status          VARCHAR(32) NOT NULL
);

CREATE TABLE asset (
    asset_id   BIGSERIAL PRIMARY KEY,
    asset_name VARCHAR(255) NOT NULL
);

CREATE TABLE user_purse (
    purse_entry_id  BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL REFERENCES users (user_id),
    initiator_id    BIGINT REFERENCES users (user_id),
    transaction_id  UUID,
    transaction_type VARCHAR(32) NOT NULL,
    amount          NUMERIC(19, 2) NOT NULL,
    balance         NUMERIC(19, 2) NOT NULL,
    comment         TEXT,
    status          VARCHAR(32) NOT NULL,
    updated_at      TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_user_purse_user_id ON user_purse (user_id);
CREATE INDEX idx_user_purse_updated_at ON user_purse (updated_at);

CREATE TABLE user_holding (
    user_id          BIGINT NOT NULL REFERENCES users (user_id),
    asset_id         BIGINT NOT NULL REFERENCES asset (asset_id),
    quantity         NUMERIC(19, 6) NOT NULL,
    purchase_amount  NUMERIC(19, 2) NOT NULL,
    updated_at       TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (user_id, asset_id)
);

CREATE TABLE transactions (
    transaction_id     UUID PRIMARY KEY,
    user_id            BIGINT NOT NULL REFERENCES users (user_id),
    asset_id           BIGINT NOT NULL REFERENCES asset (asset_id),
    transaction_type   VARCHAR(16) NOT NULL,
    quantity           NUMERIC(19, 6) NOT NULL,
    transaction_amount NUMERIC(19, 2) NOT NULL,
    timestamp          TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_transactions_user_id ON transactions (user_id);
CREATE INDEX idx_transactions_timestamp ON transactions (timestamp);

CREATE TABLE purse_import (
    import_id   UUID PRIMARY KEY,
    result_json JSONB NOT NULL
);

CREATE TABLE trade_import (
    import_id   UUID PRIMARY KEY,
    result_json JSONB NOT NULL
);
