package com.outpick.domain.presence;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;
import java.time.*;
import java.util.*;

@Component
class PresenceRegistry {
    private static final class Tab {
        final WebSocketSession socket;
        String browser;
        Long place;
        Long pendingPlace;
        boolean global;
        long seen, window;
        int messages;
        Tab(WebSocketSession socket, long now) { this.socket=socket; seen=window=now; }
    }
    record Snapshot(int connections, int browsers, Map<Long,Integer> places, boolean forceGlobal, Set<Long> refresh) {}
    private final Map<String,Tab> tabs = new HashMap<>();
    private final Set<Long> refresh = new HashSet<>();
    private boolean forceGlobal;
    private final Clock clock;
    private final Duration ttl;
    private final int limit;

    PresenceRegistry(Clock clock, @Value("${outpick.presence.ttl:90s}") Duration ttl,
                     @Value("${outpick.presence.max-connections:1000}") int limit) {
        this.clock=clock; this.ttl=ttl; this.limit=limit;
    }
    synchronized boolean open(WebSocketSession socket) {
        if (tabs.size() >= limit) return false;
        tabs.put(socket.getId(),new Tab(socket,clock.millis()));
        return true;
    }
    synchronized void connect(String sid, String browser) {
        Tab tab = tab(sid);
        if (browser == null || tab.browser != null || tabs.values().stream().filter(t -> browser.equals(t.browser)).count() >= 12)
            throw new IllegalArgumentException("Connection unavailable");
        tab.browser=browser;
    }
    private Tab tab(String sid) {
        Tab tab=tabs.get(sid);
        if (tab==null) throw new IllegalArgumentException("Session unavailable");
        return tab;
    }
    synchronized String admit(String sid) {
        Tab tab=tab(sid);
        long now=clock.millis();
        if (tab.browser==null) throw new IllegalArgumentException("Session unavailable");
        if (now-tab.window>=10_000) { tab.window=now; tab.messages=0; }
        if (++tab.messages>30) throw new IllegalArgumentException("Too many messages");
        return tab.browser;
    }
    synchronized void heartbeat(String sid) { tab(sid).seen=clock.millis(); }
    synchronized void subscribe(String sid, Long place) {
        Tab tab=tab(sid);
        if (place==null) {
            if (tab.global) throw new IllegalArgumentException("Duplicate subscription");
            tab.global=true; forceGlobal=true;
        } else {
            if (tab.place!=null || tab.pendingPlace!=null) throw new IllegalArgumentException("Leave the previous place first");
            tab.pendingPlace=place;
        }
    }
    synchronized String pendingBrowser(String sid, Long place) {
        Tab tab = tabs.get(sid);
        return tab != null && place != null && place.equals(tab.pendingPlace) ? tab.browser : null;
    }

    synchronized WebSocketSession discardFailedRegistration(String sid, Long place) {
        Tab tab = tabs.get(sid);
        if (tab == null || (place != null && !place.equals(tab.pendingPlace))) return null;
        tabs.remove(sid);
        return tab.socket;
    }

    synchronized void refreshAfterRegistration(String sid, Long place) {
        Tab tab=tabs.get(sid);
        if (tab==null) return;
        if (place==null && tab.global) forceGlobal=true;
        if (place != null && place.equals(tab.pendingPlace)) {
            tab.pendingPlace = null;
            tab.place = place;
            refresh.add(place);
        }
    }
    synchronized void unsubscribe(String sid, Long place) {
        Tab tab=tab(sid);
        if (place==null) tab.global=false;
        else if (place.equals(tab.pendingPlace)) tab.pendingPlace=null;
        else if (place.equals(tab.place)) tab.place=null;
    }
    synchronized void close(String sid) { tabs.remove(sid); }
    synchronized List<WebSocketSession> expired() {
        List<WebSocketSession> expired=new ArrayList<>();
        long now=clock.millis();
        tabs.values().removeIf(t -> {
            if (now-t.seen < (t.browser==null ? 8000 : ttl.toMillis())) return false;
            expired.add(t.socket); return true;
        });
        return expired;
    }
    synchronized Snapshot snapshot(boolean drain) {
        Set<String> unique=new HashSet<>();
        Map<Long,Set<String>> groups=new HashMap<>();
        for (Tab tab:tabs.values()) if (tab.browser!=null) {
            unique.add(tab.browser);
            if (tab.place!=null) groups.computeIfAbsent(tab.place,k->new HashSet<>()).add(tab.browser);
        }
        Map<Long,Integer> counts=new HashMap<>();
        groups.forEach((id,set)->counts.put(id,set.size()));
        Snapshot result=new Snapshot(tabs.size(),unique.size(),counts,forceGlobal,Set.copyOf(refresh));
        if (drain) { forceGlobal=false; refresh.clear(); }
        return result;
    }
}
