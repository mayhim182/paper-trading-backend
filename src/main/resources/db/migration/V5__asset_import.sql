CREATE TABLE asset_import (
    import_id     UUID PRIMARY KEY,
    result_json   JSONB        NOT NULL,
    status        VARCHAR(32)  NOT NULL DEFAULT 'QUEUED',
    uploaded_by   BIGINT REFERENCES users (user_id),
    file_name     VARCHAR(255),
    storage_path  VARCHAR(1024),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    started_at    TIMESTAMPTZ,
    finished_at   TIMESTAMPTZ
);

CREATE INDEX idx_asset_import_status_created ON asset_import (status, created_at);
