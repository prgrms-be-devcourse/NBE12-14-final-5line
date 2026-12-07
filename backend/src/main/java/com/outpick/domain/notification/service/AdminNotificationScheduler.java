package com.outpick.domain.notification.service;

import com.outpick.domain.notification.repository.AdminNotificationStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@RequiredArgsConstructor
public class AdminNotificationScheduler {
    private static final int BATCH_SIZE = 100;

    private final AdminNotificationStore store;
    private final AdminNotificationProcessor processor;

    @Scheduled(fixedDelayString = "${outpick.admin-notifications.poll-delay:5s}",
            initialDelayString = "${outpick.admin-notifications.poll-delay:5s}")
    public void processPendingEvents() {
        long afterId = 0;
        while (true) {
            var eventIds = store.findPendingIdsAfter(afterId, BATCH_SIZE);
            for (long eventId : eventIds) {
                try {
                    processor.process(eventId);
                } catch (RuntimeException exception) {
                    log.warn("관리자 알림 처리 실패. eventId={}", eventId, exception);
                }
            }
            if (eventIds.size() < BATCH_SIZE) {
                return;
            }
            afterId = eventIds.getLast();
        }
    }
}
