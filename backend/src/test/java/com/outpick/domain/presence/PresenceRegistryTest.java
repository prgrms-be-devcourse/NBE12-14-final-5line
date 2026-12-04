package com.outpick.domain.presence;

import org.junit.jupiter.api.Test;
import org.springframework.web.socket.WebSocketSession;
import java.time.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class PresenceRegistryTest {
    final Clock clock = mock(Clock.class);
    final PresenceRegistry registry = new PresenceRegistry(clock, Duration.ofSeconds(90), 4);

    private void enter(String id, String browser, Long place) {
        var socket = mock(WebSocketSession.class);
        when(socket.getId()).thenReturn(id);
        assertThat(registry.open(socket)).isTrue();
        registry.connect(id, browser);
        registry.subscribe(id, place);
        registry.refreshAfterRegistration(id, place);
    }

    @Test void countsBrowsersPerRoomAndSurvivesLateClose() {
        enter("1", "a", 11L);
        enter("2", "a", 11L);
        enter("3", "b", 11L);
        assertThat(registry.snapshot(false).places()).containsEntry(11L, 2);
        registry.unsubscribe("2", 11L);
        registry.subscribe("2", 12L);
        registry.refreshAfterRegistration("2", 12L);
        registry.close("1");
        registry.close("1");
        var state = registry.snapshot(false);
        assertThat(state.browsers()).isEqualTo(2);
        assertThat(state.places()).containsEntry(11L, 1).containsEntry(12L, 1);
    }

    @Test void expiresStaleTabWithoutExpiringActiveTab() {
        enter("1", "a", 7L);
        enter("2", "a", 7L);
        when(clock.millis()).thenReturn(80000L);
        registry.heartbeat("2");
        when(clock.millis()).thenReturn(90000L);
        assertThat(registry.expired()).hasSize(1);
        registry.close("1");
        assertThat(registry.snapshot(false).browsers()).isEqualTo(1);
        when(clock.millis()).thenReturn(170000L);
        assertThat(registry.expired()).hasSize(1);
        assertThat(registry.snapshot(false).places()).isEmpty();
    }

    @Test void ticketIsSingleUseAndCookiesDeduplicateTabs() {
        var access = new PresenceAccess(Clock.systemUTC(),"",3);
        var a = access.issue(null,"loopback");
        var b = access.issue(a.cookie(),"loopback");
        assertThat(access.consume(a.ticket())).isEqualTo(access.consume(b.ticket()));
        assertThat(access.consume(a.ticket())).isNull();
        var c = access.issue("invalid","loopback");
        assertThat(c.cookie()).isNotEqualTo(a.cookie());
        assertThatThrownBy(()->access.issue(null,"loopback")).isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
    }
}
