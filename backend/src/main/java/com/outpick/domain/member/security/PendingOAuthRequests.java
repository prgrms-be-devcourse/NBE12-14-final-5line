package com.outpick.domain.member.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.web.util.WebUtils;

final class PendingOAuthRequests implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {
    private static final String KEY = PendingOAuthRequests.class.getName();
    private static final int LIMIT = 8;
    private static final Duration TTL = Duration.ofMinutes(5);
    private final Clock clock;

    PendingOAuthRequests(Clock clock) {
        this.clock = clock;
    }

    private record Entry(OAuth2AuthorizationRequest request, Instant expires) {}

    @SuppressWarnings("unchecked")
    private LinkedHashMap<String, Entry> pending(HttpSession session) {
        var entries = (LinkedHashMap<String, Entry>) session.getAttribute(KEY);
        if (entries == null) {
            entries = new LinkedHashMap<>();
            session.setAttribute(KEY, entries);
        }
        Instant now = clock.instant();
        entries.values().removeIf(entry -> !entry.expires().isAfter(now));
        return entries;
    }

    @Override
    public void saveAuthorizationRequest(OAuth2AuthorizationRequest auth, HttpServletRequest req, HttpServletResponse res) {
        if (auth == null) {
            removeAuthorizationRequest(req, res);
            return;
        }
        var session = req.getSession();
        session.setMaxInactiveInterval((int) TTL.toSeconds());
        synchronized (WebUtils.getSessionMutex(session)) {
            var entries = pending(session);
            entries.put(auth.getState(), new Entry(auth, clock.instant().plus(TTL)));
            if (entries.size() > LIMIT) entries.pollFirstEntry();
        }
    }

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest req) {
        return lookup(req, false);
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest req, HttpServletResponse res) {
        return lookup(req, true);
    }

    private OAuth2AuthorizationRequest lookup(HttpServletRequest req, boolean consume) {
        var session = req.getSession(false);
        if (session == null) return null;
        synchronized (WebUtils.getSessionMutex(session)) {
            var entries = pending(session);
            String state = req.getParameter("state");
            Entry entry = entries.get(state);
            if (entry == null || !req.getServletPath().equals(
                    java.net.URI.create(entry.request().getRedirectUri()).getPath())) return null;
            if (consume) {
                entries.remove(state);
                if (entries.isEmpty()) session.removeAttribute(KEY);
                req.setAttribute(KEY, entry.request());
            }
            return entry.request();
        }
    }

    static OAuth2AuthorizationRequest consumed(HttpServletRequest request) {
        return (OAuth2AuthorizationRequest) request.getAttribute(KEY);
    }
}
