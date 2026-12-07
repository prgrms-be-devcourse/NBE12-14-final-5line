ALTER TABLE `user`
    DROP CHECK ck_user_login_method,
    ADD CONSTRAINT ck_user_login_method_v59 CHECK (
        (social_provider IS NULL AND social_subject IS NULL AND email IS NOT NULL AND password_hash IS NOT NULL)
        OR (social_provider IS NOT NULL AND social_provider IN ('google', 'kakao', 'naver')
            AND social_subject IS NOT NULL AND email IS NULL AND password_hash IS NULL)
    );
