CREATE TABLE admin_notification_event (
    event_id BIGINT NOT NULL AUTO_INCREMENT,
    event_type VARCHAR(30) NOT NULL,
    target_id BIGINT NOT NULL,
    task_status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    processed_at DATETIME(6) NULL,
    PRIMARY KEY (event_id),
    CONSTRAINT ck_admin_notification_event_type CHECK (event_type IN ('OPERATING_REVIEW', 'PLACE_REPORT')),
    CONSTRAINT ck_admin_notification_event_status CHECK (task_status IN ('PENDING', 'COMPLETED')),
    KEY ix_admin_notification_event_pending (task_status, event_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE admin_notification (
    notification_id BIGINT NOT NULL AUTO_INCREMENT,
    event_id BIGINT NOT NULL,
    recipient_user_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    read_at DATETIME(6) NULL,
    PRIMARY KEY (notification_id),
    CONSTRAINT uk_admin_notification_event_user UNIQUE (event_id, recipient_user_id),
    CONSTRAINT fk_admin_notification_event FOREIGN KEY (event_id) REFERENCES admin_notification_event (event_id),
    CONSTRAINT fk_admin_notification_user FOREIGN KEY (recipient_user_id) REFERENCES `user` (user_id) ON DELETE CASCADE,
    KEY ix_admin_notification_recipient (recipient_user_id, notification_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
