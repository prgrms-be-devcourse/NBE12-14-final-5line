package com.outpick.domain.member.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class PasswordResetDeliveryTests {
    @Test
    void slowAndFailingMailDoesNotBlockIntakeAndIsCounted() throws Exception {
        var resets = mock(PasswordResetService.class);
        var mailer = mock(PasswordResetMailer.class);
        var message = new PasswordResetService.ResetMail("fixture@example.test", "fixture");
        when(resets.request(message.email())).thenReturn(Optional.of(message));
        when(resets.request("unknown@example.test")).thenReturn(Optional.empty());
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        doAnswer(call -> {
            entered.countDown();
            release.await(5, TimeUnit.SECONDS);
            throw new IllegalStateException("synthetic SMTP failure");
        }).when(mailer).send(message);
        var metrics = new SimpleMeterRegistry();
        try {
            var delivery = new PasswordResetDelivery(resets, mailer, metrics);
            try {
                delivery.enqueue(message.email());
                assertThat(entered.await(3, TimeUnit.SECONDS)).isTrue();
                delivery.enqueue("unknown@example.test");
                verify(resets, timeout(2000)).request("unknown@example.test");
            } finally {
                release.countDown();
                delivery.stop();
            }
            assertThat(metrics.get("outpick.reset.mail").tag("outcome","failed").counter().count()).isEqualTo(1);
            verify(mailer, times(1)).send(any());
        } finally {
            metrics.close();
        }
    }
}
