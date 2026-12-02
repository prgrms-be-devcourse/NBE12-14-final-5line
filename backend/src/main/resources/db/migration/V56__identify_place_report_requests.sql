CREATE TABLE place_report_receipt (
    requester_id BIGINT NOT NULL,
    request_key CHAR(36) NOT NULL,
    correction_request_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (requester_id, request_key),
    INDEX ix_report_receipt_time (requester_id, created_at),
    FOREIGN KEY (requester_id) REFERENCES `user`(user_id) ON DELETE CASCADE,
    FOREIGN KEY (correction_request_id) REFERENCES correction_request(correction_request_id) ON DELETE CASCADE
);
