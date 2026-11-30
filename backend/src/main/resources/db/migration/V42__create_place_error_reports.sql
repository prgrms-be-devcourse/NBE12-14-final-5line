CREATE TABLE place_error_report (
 report_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 place_id BIGINT NOT NULL,
 reporter_id BIGINT NULL,
 processor_id BIGINT NULL,
 category VARCHAR(30) NOT NULL,
 description TEXT NOT NULL,
 source_url VARCHAR(1000) NULL,
 status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
 response_memo VARCHAR(1000) NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 processed_at DATETIME(6) NULL,
 CONSTRAINT fk_place_error_place FOREIGN KEY (place_id) REFERENCES place(place_id),
 CONSTRAINT fk_place_error_reporter FOREIGN KEY (reporter_id) REFERENCES `user`(user_id) ON DELETE SET NULL,
 CONSTRAINT fk_place_error_processor FOREIGN KEY (processor_id) REFERENCES `user`(user_id) ON DELETE SET NULL,
 CONSTRAINT ck_place_error_status CHECK (status IN ('PENDING','IN_REVIEW','RESOLVED','REJECTED')),
 INDEX ix_place_error_status (status, created_at),
 INDEX ix_place_error_reporter (reporter_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
