ALTER TABLE place_detail_fact ADD COLUMN review_due_at DATETIME NULL;
ALTER TABLE place_price ADD COLUMN review_due_at DATETIME NULL;
ALTER TABLE place_operating_info ADD COLUMN review_due_at DATETIME NULL;
UPDATE place_detail_fact SET review_due_at=CASE WHEN field_key IN ('operatingHours','restDays','contactPhone','feeInfo','openingPeriod','openingDate','closingDate','operationStatus') THEN DATE_ADD(COALESCE(checked_at,verified_at),INTERVAL 30 DAY) ELSE DATE_ADD(COALESCE(checked_at,verified_at),INTERVAL 90 DAY) END WHERE verified_at IS NOT NULL;
UPDATE place_price SET review_due_at=DATE_ADD(COALESCE(checked_at,verified_at),INTERVAL 30 DAY) WHERE verified_at IS NOT NULL;
UPDATE place_operating_info SET review_due_at=DATE_ADD(COALESCE(compared_at,verified_at),INTERVAL 30 DAY) WHERE verified_at IS NOT NULL;
CREATE TABLE place_verification_audit (
 audit_id BIGINT AUTO_INCREMENT PRIMARY KEY,
 place_id BIGINT NOT NULL,
 entity_kind VARCHAR(20) NOT NULL,
 entity_id BIGINT NOT NULL,
 field_key VARCHAR(80) NULL,
 action VARCHAR(30) NOT NULL,
 actor_id BIGINT NULL,
 source_url VARCHAR(1000) NULL,
 checked_at DATETIME NULL,
 verified_at DATETIME NULL,
 review_due_at DATETIME NULL,
 recorded_at DATETIME NOT NULL,
 INDEX ix_verification_audit_place(place_id,recorded_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
