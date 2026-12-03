CREATE TABLE admin_notification_email_job (
    notification_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    attempts INT NOT NULL DEFAULT 0,
    available_at DATETIME(6) NULL DEFAULT CURRENT_TIMESTAMP(6),
    sent_at DATETIME(6) NULL,
    PRIMARY KEY (notification_id),
    CONSTRAINT fk_admin_email_job_notification FOREIGN KEY (notification_id)
        REFERENCES admin_notification (notification_id) ON DELETE CASCADE,
    CONSTRAINT ck_admin_email_job_status CHECK (status IN ('PENDING', 'SENDING', 'SENT', 'FAILED', 'SKIPPED')),
    KEY ix_admin_email_job_due (available_at, notification_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
