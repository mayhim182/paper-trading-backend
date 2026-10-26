ALTER TABLE asset
    DROP CONSTRAINT IF EXISTS chk_asset_price_positive;

ALTER TABLE asset
    DROP COLUMN IF EXISTS asset_price;
