ALTER TABLE purse_import
    ADD COLUMN status       VARCHAR(32)  NOT NULL DEFAULT 'COMPLETED',
    ADD COLUMN uploaded_by  BIGINT REFERENCES users (user_id),
    ADD COLUMN file_name    VARCHAR(255),
    ADD COLUMN storage_path VARCHAR(1024),
    ADD COLUMN created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    ADD COLUMN started_at   TIMESTAMPTZ,
    ADD COLUMN finished_at  TIMESTAMPTZ;

CREATE INDEX idx_purse_import_status_created ON purse_import (status, created_at);
