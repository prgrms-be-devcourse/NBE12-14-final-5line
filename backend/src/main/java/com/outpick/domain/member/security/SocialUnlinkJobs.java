package com.outpick.domain.member.security;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@Slf4j
public class SocialUnlinkJobs {
    private static final int MAX_ATTEMPTS = 5;
    private final SecureRandom random = new SecureRandom();
    private final JdbcTemplate jdbc;
    private final Environment env;
    private final ProviderRevocation providerApi;
    private final TransactionTemplate transaction;

    public SocialUnlinkJobs(JdbcTemplate jdbc, Environment env, ProviderRevocation providerApi,
                            PlatformTransactionManager transactions) {
        this.jdbc = jdbc;
        this.env = env;
        this.providerApi = providerApi;
        this.transaction = new TransactionTemplate(transactions);
    }

    @org.springframework.transaction.annotation.Transactional(propagation =
            org.springframework.transaction.annotation.Propagation.MANDATORY)
    public String enqueue(String provider, String subject, String token, Instant tokenExpiry) {
        String id = UUID.randomUUID().toString();
        long ttl = tokenExpiry == null ? 3600 : Math.min(3600, Duration.between(Instant.now(), tokenExpiry).toSeconds());
        boolean usable = ttl > 0 && token != null && !token.isBlank();
        byte[] payload = usable ? encrypt(id, provider, subject + "\n" + token) : null;
        jdbc.update("""
                INSERT INTO social_unlink_job(id, provider, encrypted_payload, status, available_at, expires_at)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP(6), TIMESTAMPADD(SECOND, ?, CURRENT_TIMESTAMP(6)))
                """, id, provider, payload, usable ? "PENDING" : "FAILED", Math.max(ttl, 0));
        return id;
    }

    private SecretKeySpec key(String provider) throws GeneralSecurityException {
        String configured = env.getProperty("SOCIAL_UNLINK_KEY_BASE64", "");
        if (!configured.isBlank()) {
            byte[] bytes = Base64.getDecoder().decode(configured);
            if (bytes.length != 32) throw new IllegalStateException("Invalid social unlink key length");
            return new SecretKeySpec(bytes, "AES");
        }
        // These confidential clients already require a persistent server-side secret.
        var hmac = Mac.getInstance("HmacSHA256");
        byte[] secret = env.getRequiredProperty(provider.toUpperCase(Locale.ROOT) + "_CLIENT_SECRET")
                .getBytes(StandardCharsets.UTF_8);
        hmac.init(new SecretKeySpec(secret, "HmacSHA256"));
        return new SecretKeySpec(hmac.doFinal(("OUTPICK/unlink/v1/" + provider).getBytes(StandardCharsets.UTF_8)), "AES");
    }

    private Cipher cipher(int mode, String id, String provider, byte[] nonce) throws GeneralSecurityException {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, key(provider), new GCMParameterSpec(128, nonce));
        cipher.updateAAD((id + "/" + provider).getBytes(StandardCharsets.UTF_8));
        return cipher;
    }

    private byte[] encrypt(String id, String provider, String value) {
        byte[] nonce = new byte[12];
        random.nextBytes(nonce);
        try {
            byte[] sealed = cipher(Cipher.ENCRYPT_MODE, id, provider, nonce).doFinal(value.getBytes(StandardCharsets.UTF_8));
            return ByteBuffer.allocate(nonce.length + sealed.length).put(nonce).put(sealed).array();
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("Cannot protect unlink job");
        }
    }

    private record Claim(String provider, byte[] payload, int attempt) {}

    public boolean process(String id) {
        // Commit the lease before network I/O. An interrupted worker can be replaced after 45 seconds.
        Claim job = transaction.execute(status -> {
            int changed = jdbc.update("""
                    UPDATE social_unlink_job SET attempts=attempts+1, available_at=TIMESTAMPADD(SECOND,45,CURRENT_TIMESTAMP(6))
                    WHERE id=? AND status='PENDING' AND attempts<? AND available_at<=CURRENT_TIMESTAMP(6)
                    AND expires_at>CURRENT_TIMESTAMP(6)
                    """, id, MAX_ATTEMPTS);
            if (changed == 0) return null;
            return jdbc.queryForObject("SELECT provider, encrypted_payload, attempts FROM social_unlink_job WHERE id=?",
                    (rs, i) -> new Claim(rs.getString(1), rs.getBytes(2), rs.getInt(3)), id);
        });
        if (job == null) return false;
        boolean ok = false;
        try {
            byte[] data = job.payload();
            byte[] plain = cipher(Cipher.DECRYPT_MODE, id, job.provider(), Arrays.copyOf(data, 12))
                    .doFinal(data, 12, data.length - 12);
            String[] parts = new String(plain, StandardCharsets.UTF_8).split("\n", 2);
            ok = providerApi.revoke(job.provider(), parts[0], parts[1]);
        } catch (RuntimeException | GeneralSecurityException failure) {
            // HTTP exception messages may contain response bodies and credentials.
            log.warn("Social unlink attempt unsuccessful: provider={}, job={}, attempt={}", job.provider(), id, job.attempt());
        }
        if (ok) {
            jdbc.update("DELETE FROM social_unlink_job WHERE id=? AND status='PENDING' AND attempts=?", id, job.attempt());
        } else if (job.attempt() == MAX_ATTEMPTS) {
            jdbc.update("UPDATE social_unlink_job SET status='FAILED', encrypted_payload=NULL WHERE id=? AND attempts=?",
                    id, job.attempt());
        } else {
            int delaySeconds = 30 << (job.attempt() - 1);
            jdbc.update("""
                    UPDATE social_unlink_job SET available_at=TIMESTAMPADD(SECOND,?,CURRENT_TIMESTAMP(6))
                    WHERE id=? AND status='PENDING' AND attempts=?
                    """, delaySeconds, id, job.attempt());
        }
        return ok;
    }

    @Scheduled(fixedDelayString = "${outpick.social.unlink-poll:15s}", initialDelayString = "${outpick.social.unlink-poll:15s}")
    public void retryDue() {
        jdbc.update("""
                UPDATE social_unlink_job SET status='FAILED', encrypted_payload=NULL WHERE status='PENDING'
                AND (expires_at<=CURRENT_TIMESTAMP(6) OR (attempts>=? AND available_at<=CURRENT_TIMESTAMP(6)))
                """, MAX_ATTEMPTS);
        List<String> due = jdbc.queryForList("""
                SELECT id FROM social_unlink_job WHERE status='PENDING' AND available_at<=CURRENT_TIMESTAMP(6)
                AND expires_at>CURRENT_TIMESTAMP(6) ORDER BY available_at, id LIMIT 25
                """, String.class);
        due.forEach(this::process);
    }
}
