package com.outpick.domain.presence;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;
import java.util.*;

@RestController
class PresenceApi {
    private final PresenceAccess access;
    private final PresenceRegistry registry;
    private final ViewLedger ledger;
    private final boolean secure;
    private final Duration interval;

    PresenceApi(PresenceAccess access, PresenceRegistry registry, ViewLedger ledger,
                @Value("${app.auth.cookie-secure:false}") boolean secure,
                @Value("${outpick.presence.heartbeat:30s}") Duration interval) {
        this.access=access; this.registry=registry; this.ledger=ledger; this.secure=secure; this.interval=interval;
    }
    @PostMapping("/presence/ticket")
    ResponseEntity<?> ticket(@CookieValue(value=PresenceAccess.COOKIE,required=false) String cookie,HttpServletRequest request) {
        var grant=access.issue(cookie,request.getRemoteAddr());
        var response=ResponseEntity.ok().cacheControl(CacheControl.noStore());
        if (!grant.cookie().equals(cookie)) response.header(HttpHeaders.SET_COOKIE,ResponseCookie.from(PresenceAccess.COOKIE,grant.cookie())
                .httpOnly(true).secure(secure).sameSite("Strict").path("/api/v1/presence").maxAge(Duration.ofDays(30)).build().toString());
        return response.body(Map.of("ticket",grant.ticket(),"heartbeatMs",interval.toMillis()));
    }
    @GetMapping("/admin/presence")
    ResponseEntity<?> dashboard() {
        var state=registry.snapshot(false);
        var places=ledger.stats(state.places().keySet());
        var top=places.values().stream().sorted(Comparator.comparingInt((ViewLedger.Stats p)->state.places().get(p.placeId())).reversed()
                        .thenComparingLong(ViewLedger.Stats::placeId)).limit(20)
                .map(p->Map.of("place",p,"active",state.places().get(p.placeId()))).toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("connections",state.connections(),
                "active",state.browsers(),"places",top,"views",ledger.totals()));
    }
}
