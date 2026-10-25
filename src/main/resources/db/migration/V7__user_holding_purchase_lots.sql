ALTER TABLE user_holding DROP CONSTRAINT user_holding_pkey;

ALTER TABLE user_holding
    ADD COLUMN holding_lot_id BIGSERIAL;

ALTER TABLE user_holding
    ADD COLUMN unit_price NUMERIC(19, 6);

UPDATE user_holding
SET unit_price = CASE
    WHEN quantity > 0 THEN ROUND(purchase_amount / quantity, 6)
    ELSE 0
END;

ALTER TABLE user_holding
    ALTER COLUMN unit_price SET NOT NULL;

ALTER TABLE user_holding
    ADD PRIMARY KEY (holding_lot_id);

CREATE INDEX idx_user_holding_user_asset ON user_holding (user_id, asset_id);
CREATE INDEX idx_user_holding_user_asset_purchased ON user_holding (user_id, asset_id, updated_at);
