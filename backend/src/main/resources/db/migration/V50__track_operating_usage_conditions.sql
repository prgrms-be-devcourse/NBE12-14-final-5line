ALTER TABLE place_operating_info
    ADD COLUMN booking_info TEXT NULL,
    ADD COLUMN restriction_info TEXT NULL;

ALTER TABLE place_operating_change_candidate
    DROP CHECK ck_operating_candidate_field,
    ADD CONSTRAINT ck_operating_candidate_field CHECK (
        field_name IN ('operatingHours', 'restDays', 'contactPhone', 'openingPeriod', 'feeInfo', 'booking', 'restriction')
    );
