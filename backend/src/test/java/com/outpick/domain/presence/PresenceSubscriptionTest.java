package com.outpick.domain.presence;

import java.time.Clock;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.*;
import org.springframework.messaging.simp.broker.SimpleBrokerMessageHandler;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.stomp.*;
import org.springframework.messaging.support.*;
import org.springframework.web.socket.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class PresenceSubscriptionTest {
    final PresenceRegistry registry = new PresenceRegistry(Clock.systemUTC(), Duration.ofSeconds(90), 4);
    final ViewLedger ledger = mock(ViewLedger.class);
    final WebSocketSession socket = mock(WebSocketSession.class);
    final SimpleBrokerMessageHandler broker = mock(SimpleBrokerMessageHandler.class);
    final MessageChannel channel = mock(MessageChannel.class);
    final Registration config = new Registration();
    static class Registration extends ChannelRegistration {
        ExecutorChannelInterceptor interceptor() {
            return (ExecutorChannelInterceptor) getInterceptors().getFirst();
        }
    }

    @BeforeEach void connect() {
        when(socket.getId()).thenReturn("tab");
        registry.open(socket);
        registry.connect("tab", "browser");
        new PresenceSocket(null, registry, null, ledger, null).configureClientInboundChannel(config);
    }

    Message<byte[]> subscribe(long place) {
        var frame = StompHeaderAccessor.create(StompCommand.SUBSCRIBE);
        frame.setSessionId("tab");
        frame.setSubscriptionId("place-" + place);
        frame.setDestination(PresenceSocket.PLACES + place);
        var message = MessageBuilder.createMessage(new byte[0], frame.getMessageHeaders());
        config.interceptor().preSend(message, channel);
        return message;
    }

    @Test void acceptedOnceAndRejectedSecondPlaceDoesNotCount() {
        var message = subscribe(11);
        assertThat(registry.snapshot(false).places()).isEmpty();
        assertThatThrownBy(() -> subscribe(12)).isInstanceOf(IllegalArgumentException.class);
        verify(ledger, never()).visit(anyLong(), anyString());
        config.interceptor().afterMessageHandled(message, channel, broker, null);
        config.interceptor().afterMessageHandled(message, channel, broker, null);
        assertThatThrownBy(() -> subscribe(11)).isInstanceOf(IllegalArgumentException.class);
        verify(ledger).visit(11, "browser");
        verify(ledger, never()).visit(eq(12L), anyString());
        assertThat(registry.snapshot(false).places()).containsOnly(entry(11L, 1));
    }

    @Test void brokerFailureClearsReservationWithoutCounting() throws Exception {
        var message = subscribe(11);
        config.interceptor().afterMessageHandled(message, channel, broker, new IllegalStateException());
        verify(ledger, never()).visit(anyLong(), anyString());
        verify(socket).close(CloseStatus.SERVER_ERROR);
        assertThat(registry.snapshot(false).connections()).isZero();
    }

    @Test void persistenceFailureClosesBrokerSubscriptionAndClearsReservation() throws Exception {
        var message = subscribe(11);
        doThrow(new IllegalStateException()).when(ledger).visit(11, "browser");
        assertThatThrownBy(() -> config.interceptor().afterMessageHandled(message, channel, broker, null))
            .isInstanceOf(IllegalStateException.class);
        verify(socket).close(CloseStatus.SERVER_ERROR);
        assertThat(registry.snapshot(false).connections()).isZero();
        assertThat(registry.pendingBrowser("tab", 11L)).isNull();
    }

    @Test void unpublishedPlaceRejectedBeforeReservation() {
        doThrow(new IllegalArgumentException()).when(ledger).requirePublished(11);
        assertThatThrownBy(() -> subscribe(11)).isInstanceOf(IllegalArgumentException.class);
        verify(ledger, never()).visit(anyLong(), anyString());
        assertThat(registry.pendingBrowser("tab", 11L)).isNull();
    }
}
