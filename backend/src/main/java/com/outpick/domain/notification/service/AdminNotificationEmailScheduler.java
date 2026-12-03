package com.outpick.domain.notification.service;

import com.outpick.domain.notification.repository.AdminNotificationEmailStore;
import com.outpick.domain.notification.repository.AdminNotificationEmailStore.Job;
import com.outpick.domain.notification.repository.AdminNotificationEmailStore.Outcome;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@RequiredArgsConstructor
public class AdminNotificationEmailScheduler {
    private static final int BATCH_SIZE = 20;
    private static final int MAX_ATTEMPTS = 3;
    private final AdminNotificationEmailStore store;
    private final AdminNotificationMailer mailer;

    @Scheduled(fixedDelayString = "${outpick.admin-notifications.email-poll-delay:10s}",
            initialDelayString = "${outpick.admin-notifications.email-poll-delay:10s}",
            scheduler = "adminNotificationEmailTaskScheduler")
    public void sendDueEmails() {
        for (var job : store.findDue(BATCH_SIZE)) {
            try {
                process(job);
            } catch (RuntimeException exception) {
                log.warn("관리자 메일 작업 처리 실패. notificationId={}, error={}",
                        job.notificationId(), exception.getClass().getSimpleName());
            }
        }
    }

    private void process(Job job) {
        if (job.attempts() >= MAX_ATTEMPTS) {
            store.failExpired(job);
            log.warn("관리자 메일 발송 확인 만료. notificationId={}", job.notificationId());
            return;
        }
        if (!store.claim(job)) {
            return;
        }
        var target = store.findActiveTarget(job.notificationId());
        if (target.isEmpty()) {
            store.finish(job, Outcome.SKIPPED);
            return;
        }
        try {
            mailer.send(target.get());
        } catch (MailException exception) {
            var outcome = job.attempts() + 1 == MAX_ATTEMPTS ? Outcome.FAILED : Outcome.PENDING;
            store.finish(job, outcome);
            log.warn("관리자 메일 발송 실패. notificationId={}, attempt={}, error={}",
                    job.notificationId(), job.attempts() + 1, exception.getClass().getSimpleName());
            return;
        }
        store.finish(job, Outcome.SENT);
    }
}
