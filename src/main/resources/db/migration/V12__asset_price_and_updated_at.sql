ALTER TABLE asset
    ADD COLUMN asset_price NUMERIC(19, 4),
    ADD COLUMN price_updated_at TIMESTAMPTZ;

ALTER TABLE asset
    ADD CONSTRAINT chk_asset_price_positive CHECK (asset_price IS NULL OR asset_price > 0),
    ADD CONSTRAINT chk_asset_price_updated_at CHECK ((asset_price IS NULL) = (price_updated_at IS NULL));
