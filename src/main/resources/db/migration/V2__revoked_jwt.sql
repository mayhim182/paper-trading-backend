CREATE TABLE revoked_jwt (
    jti         VARCHAR(64) PRIMARY KEY,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_revoked_jwt_expires_at ON revoked_jwt (expires_at);
