CREATE TABLE auth_request_window (
    bucket_key CHAR(64) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    request_count INT NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    INDEX ix_auth_window_expiry (expires_at)
);
