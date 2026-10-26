UPDATE asset
SET asset_status = 'INACTIVE'
WHERE asset_status = 'DELISTED';

ALTER TABLE asset
    DROP CONSTRAINT IF EXISTS chk_asset_status;

ALTER TABLE asset
    ADD CONSTRAINT chk_asset_status CHECK (asset_status IN ('ACTIVE', 'INACTIVE'));
