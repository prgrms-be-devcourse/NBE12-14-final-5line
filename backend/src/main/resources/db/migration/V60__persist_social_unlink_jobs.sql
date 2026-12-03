CREATE TABLE social_unlink_job (
    id CHAR(36) PRIMARY KEY,
    provider VARCHAR(12) NOT NULL,
    encrypted_payload BLOB,
    attempts INT NOT NULL DEFAULT 0,
    status VARCHAR(12) NOT NULL,
    available_at TIMESTAMP(6) NOT NULL,
    expires_at TIMESTAMP(6) NOT NULL,
    INDEX ix_unlink_due (status, available_at),
    INDEX ix_unlink_expiry (status, expires_at)
);
