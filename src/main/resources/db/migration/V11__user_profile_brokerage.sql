ALTER TABLE user_profile
    ADD COLUMN brokerage_type VARCHAR(16) NOT NULL DEFAULT 'PERCENTAGE',
    ADD COLUMN brokerage_value NUMERIC(19, 4) NOT NULL DEFAULT 20;

ALTER TABLE user_profile
    ADD CONSTRAINT chk_user_profile_brokerage_type CHECK (brokerage_type IN ('FIXED', 'PERCENTAGE')),
    ADD CONSTRAINT chk_user_profile_brokerage_value CHECK (
        brokerage_value >= 0
        AND (brokerage_type <> 'PERCENTAGE' OR brokerage_value <= 100));
