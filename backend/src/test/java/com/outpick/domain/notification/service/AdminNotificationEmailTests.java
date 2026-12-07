package com.outpick.domain.notification.service;

import com.outpick.domain.notification.repository.AdminNotificationEmailStore;
import com.outpick.domain.notification.repository.AdminNotificationEmailStore.Job;
import com.outpick.domain.notification.repository.AdminNotificationEmailStore.MailTarget;
import com.outpick.domain.notification.repository.AdminNotificationEmailStore.Outcome;
import com.outpick.domain.notification.repository.AdminNotificationStore;
import com.outpick.domain.notification.repository.AdminNotificationStore.Recipient;
import com.outpick.domain.notification.service.NotificationStreamDispatch.AdminNotificationsSaved;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminNotificationEmailTests {
    private final AdminNotificationEmailStore emailJobs = mock(AdminNotificationEmailStore.class);
    private final JavaMailSender sender = mock(JavaMailSender.class);
    private final AdminNotificationMailer mailer =
            new AdminNotificationMailer(sender, "no-reply@outpick.local", "http://localhost:3000/");
    private final AdminNotificationEmailScheduler scheduler = new AdminNotificationEmailScheduler(emailJobs, mailer);

    @Test
    void enqueuesOfflineAdminBeforeCompletingTheNotificationEvent() {
        var notifications = mock(AdminNotificationStore.class);
        var streams = mock(NotificationStreamService.class);
        var events = mock(ApplicationEventPublisher.class);
        when(notifications.lockIfPending(7)).thenReturn(true, false);
        when(notifications.findRecipientsWithoutEmailJob(7)).thenReturn(List.of(new Recipient(42, 121), new Recipient(43, 122)));
        when(streams.hasAdminConnection(42)).thenReturn(true);
        var processor = new AdminNotificationProcessor(notifications, emailJobs, streams, events);

        processor.process(7);
        processor.process(7);

        var order = inOrder(notifications, emailJobs, events);
        order.verify(notifications).insertForAdmins(7);
        order.verify(emailJobs).enqueue(122);
        order.verify(notifications).complete(7);
        order.verify(events).publishEvent(new AdminNotificationsSaved(7));
        verify(emailJobs, never()).enqueue(121);
        verify(emailJobs).enqueue(122);
    }

    @ParameterizedTest
    @CsvSource({
            "OPERATING_REVIEW, 새 운영 정보 검수 요청, /admin/operating-changes/?placeId=50",
            "PLACE_REPORT, 새 장소 오류 제보, /admin/place-reports/?id=50"
    })
    void sendsClaimedJobsWithTheSharedSenderAndTheCorrectLink(String type, String title, String path) {
        var job = new Job(122, 0);
        when(emailJobs.findDue(20)).thenReturn(List.of(job));
        when(emailJobs.claim(job)).thenReturn(true);
        when(emailJobs.findActiveTarget(122)).thenReturn(Optional.of(new MailTarget("admin@example.test", type, 50, "테스트 장소", null)));

        scheduler.sendDueEmails();

        var message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        var order = inOrder(emailJobs, sender);
        order.verify(emailJobs).claim(job);
        order.verify(sender).send(message.capture());
        order.verify(emailJobs).finish(job, Outcome.SENT);
        assertThat(message.getValue().getFrom()).isEqualTo("no-reply@outpick.local");
        assertThat(message.getValue().getTo()).containsExactly("admin@example.test");
        assertThat(message.getValue().getSubject()).isEqualTo("[OUTPICK] " + title);
        assertThat(message.getValue().getText()).contains("테스트 장소", "http://localhost:3000" + path);
    }

    @ParameterizedTest
    @CsvSource({"0, PENDING", "1, PENDING", "2, FAILED"})
    void retriesOnlyTheMailJobWithinTheAttemptLimit(int attempts, Outcome outcome) {
        var job = new Job(122, attempts);
        when(emailJobs.findDue(20)).thenReturn(List.of(job));
        when(emailJobs.claim(job)).thenReturn(true);
        when(emailJobs.findActiveTarget(122))
                .thenReturn(Optional.of(new MailTarget("admin@example.test", "PLACE_REPORT", 50, null, null)));
        doThrow(new MailSendException("SMTP not available")).when(sender).send(any(SimpleMailMessage.class));

        scheduler.sendDueEmails();

        verify(emailJobs).finish(job, outcome);
    }

    @Test
    void handlesExpiredClaimsAndSkipsInactiveRecipients() {
        var busy = new Job(121, 1);
        var expired = new Job(122, 3);
        var inactive = new Job(123, 0);
        when(emailJobs.findDue(20)).thenReturn(List.of(busy, expired, inactive));
        when(emailJobs.claim(inactive)).thenReturn(true);

        scheduler.sendDueEmails();

        verify(emailJobs).failExpired(expired);
        verify(emailJobs, never()).claim(expired);
        verify(emailJobs, never()).findActiveTarget(121);
        verify(emailJobs).finish(inactive, Outcome.SKIPPED);
        verify(sender, never()).send(any(SimpleMailMessage.class));
    }
}
