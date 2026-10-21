-- Extend asset with business identifier, instrument type, price, and status

ALTER TABLE asset
    ADD COLUMN asset_identifier_symbol VARCHAR(64),
    ADD COLUMN asset_type VARCHAR(16),
    ADD COLUMN asset_price NUMERIC(19, 4),
    ADD COLUMN asset_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE';

UPDATE asset
SET asset_identifier_symbol = COALESCE(asset_identifier_symbol, 'MIGRATED_' || asset_id),
    asset_type = COALESCE(asset_type, 'EQUITY'),
    asset_price = COALESCE(asset_price, 0.0001)
WHERE asset_identifier_symbol IS NULL
   OR asset_type IS NULL
   OR asset_price IS NULL;

ALTER TABLE asset
    ALTER COLUMN asset_identifier_symbol SET NOT NULL,
    ALTER COLUMN asset_type SET NOT NULL,
    ALTER COLUMN asset_price SET NOT NULL;

ALTER TABLE asset
    ADD CONSTRAINT chk_asset_type CHECK (asset_type IN ('EQUITY', 'FUTURE', 'OPTION')),
    ADD CONSTRAINT uq_asset_identifier_symbol UNIQUE (asset_identifier_symbol),
    ADD CONSTRAINT chk_asset_price_positive CHECK (asset_price > 0),
    ADD CONSTRAINT chk_asset_status CHECK (asset_status IN ('ACTIVE', 'INACTIVE', 'DELISTED'));
