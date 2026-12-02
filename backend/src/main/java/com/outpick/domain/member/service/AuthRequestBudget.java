package com.outpick.domain.member.service;

import com.outpick.domain.member.exception.MemberErrorCode;
import com.outpick.global.error.BusinessException;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Database time and row locks give all backend instances the same admission window. */
@Service
public class AuthRequestBudget {
    private final JdbcTemplate jdbc;
    private final LoginAttemptLimiter keys;
    private final int base;
    private final int minutes;

    public AuthRequestBudget(JdbcTemplate jdbc, LoginAttemptLimiter keys,
            @Value("${app.login-limit.max-failures:5}") int base,
            @Value("${app.login-limit.window-minutes:15}") int minutes) {
        this.jdbc = jdbc;
        this.keys = keys;
        this.base = base;
        this.minutes = minutes;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void admit(String action, String email, String address) {
        consume(keys.key(action + "-ip", address), base * 20);
        consume(keys.key(action + "-member", email.strip().toLowerCase(Locale.ROOT)), base * 4);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, noRollbackFor = BusinessException.class)
    public void admitByAddress(String action, String address) {
        consume(keys.key(action + "-ip", address), base * 20);
    }

    private void consume(String key, int limit) {
        jdbc.update("""
                INSERT INTO auth_request_window(bucket_key,request_count,expires_at)
                VALUES (?,1,TIMESTAMPADD(MINUTE,?,UTC_TIMESTAMP(6)))
                ON DUPLICATE KEY UPDATE
                    request_count=IF(expires_at<=UTC_TIMESTAMP(6),1,LEAST(request_count+1,?)),
                    expires_at=IF(expires_at<=UTC_TIMESTAMP(6),TIMESTAMPADD(MINUTE,?,UTC_TIMESTAMP(6)),expires_at)
                """, key, minutes, limit + 1, minutes);
        int used = jdbc.queryForObject("SELECT request_count FROM auth_request_window WHERE bucket_key=?",Integer.class,key);
        if (used > limit) throw new BusinessException(MemberErrorCode.LOGIN_RATE_LIMITED.getErrorCode());
    }

    @Scheduled(initialDelay = 600000, fixedDelay = 60000)
    public void expireOldKeys() {
        jdbc.update("DELETE FROM auth_request_window WHERE expires_at<UTC_TIMESTAMP(6) ORDER BY expires_at LIMIT 10000");
    }
}
