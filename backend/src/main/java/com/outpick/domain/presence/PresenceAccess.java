package com.outpick.domain.presence;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

@Component
class PresenceAccess {
    static final String COOKIE = "outpick_browser";
    private final Cache<String, String> tickets = Caffeine.newBuilder().maximumSize(4096)
            .expireAfterWrite(Duration.ofSeconds(30)).build();
    private final Cache<String, AtomicInteger> budgets = Caffeine.newBuilder().maximumSize(8192)
            .expireAfterWrite(Duration.ofMinutes(1)).build();
    private final SecretKeySpec key;
    private final Clock clock;
    private final int ticketLimit;

    PresenceAccess(Clock clock, @Value("${app.auth.jwt-secret:}") String secret,
                   @Value("${outpick.presence.tickets-per-ip:120}") int ticketLimit) {
        byte[] bytes = secret.isBlank() ? new SecureRandom().generateSeed(32) : Base64.getDecoder().decode(secret);
        key = new SecretKeySpec(bytes, "HmacSHA256");
        this.clock = clock;
        this.ticketLimit = ticketLimit;
    }

    record Grant(String cookie, String ticket) {}
    Grant issue(String cookie, String remote) {
        if (budgets.get(remote, k -> new AtomicInteger()).incrementAndGet() > ticketLimit)
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        String browser = null;
        if (cookie != null && cookie.matches("[0-9a-f-]{36}\\.[0-9]{10}\\.[0-9a-f]{64}")) {
            String[] parts = cookie.split("\\.");
            String body = parts[0] + "." + parts[1];
            if (Long.parseLong(parts[1]) > clock.instant().getEpochSecond() &&
                    MessageDigest.isEqual(sign(body), HexFormat.of().parseHex(parts[2]))) browser = parts[0];
        }
        if (browser == null) {
            browser = UUID.randomUUID().toString();
            String body = browser + "." + clock.instant().plus(Duration.ofDays(30)).getEpochSecond();
            cookie = body + "." + HexFormat.of().formatHex(sign(body));
        }
        String ticket = UUID.randomUUID().toString();
        tickets.put(ticket, browser);
        return new Grant(cookie, ticket);
    }
    String consume(String ticket) {
        return ticket == null ? null : tickets.asMap().remove(ticket);
    }
    byte[] sign(String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return mac.doFinal(("outpick/presence/v1/" + value).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) { throw new IllegalStateException(e); }
    }
}
