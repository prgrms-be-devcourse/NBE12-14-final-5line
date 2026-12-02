ALTER TABLE `user`
    MODIFY COLUMN email VARCHAR(100) NULL,
    MODIFY COLUMN password_hash VARCHAR(255) NULL,
    ADD COLUMN social_provider VARCHAR(16) CHARACTER SET ascii COLLATE ascii_bin NULL,
    ADD COLUMN social_subject VARCHAR(255) CHARACTER SET ascii COLLATE ascii_bin NULL,
    ADD CONSTRAINT uk_user_social_identity UNIQUE (social_provider, social_subject),
    ADD CONSTRAINT ck_user_login_method CHECK (
        (social_provider IS NULL AND social_subject IS NULL AND email IS NOT NULL AND password_hash IS NOT NULL)
        OR (social_provider IS NOT NULL AND social_provider IN ('google', 'kakao')
            AND social_subject IS NOT NULL AND email IS NULL AND password_hash IS NULL)
    );
