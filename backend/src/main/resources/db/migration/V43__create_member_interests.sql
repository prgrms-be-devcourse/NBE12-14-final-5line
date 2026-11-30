CREATE TABLE member_interest (
 user_id BIGINT NOT NULL,
 activity_category_id BIGINT NOT NULL,
 created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 PRIMARY KEY(user_id,activity_category_id),
 INDEX ix_interest_category_user(activity_category_id,user_id),
 FOREIGN KEY(user_id) REFERENCES `user`(user_id) ON DELETE CASCADE,
 FOREIGN KEY(activity_category_id) REFERENCES activity_category(activity_category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
