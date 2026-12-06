ALTER TABLE place_verification_audit
    ADD COLUMN valid_until DATE NULL,
    ADD COLUMN resolved_at DATETIME NULL,
    ADD COLUMN previous_value TEXT NULL,
    ADD COLUMN recheck_label VARCHAR(160) NULL,
    ADD COLUMN scope_key CHAR(64) NULL,
    ADD INDEX ix_verification_audit_subject (entity_kind, entity_id, audit_id),
    ADD INDEX ix_verification_audit_recheck (action, resolved_at, audit_id);

ALTER TABLE admin_notification_event
    DROP CHECK ck_admin_notification_event_type,
    ADD CONSTRAINT ck_admin_notification_event_type
        CHECK (event_type IN ('OPERATING_REVIEW', 'PLACE_REPORT', 'EVIDENCE_RECHECK'));
