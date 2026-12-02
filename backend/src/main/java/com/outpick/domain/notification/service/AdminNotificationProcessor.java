package com.outpick.domain.notification.service;

import com.outpick.domain.notification.repository.AdminNotificationStore;
import com.outpick.domain.notification.service.NotificationStreamDispatch.AdminNotificationsSaved;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminNotificationProcessor {
    private final AdminNotificationStore store;
    private final ApplicationEventPublisher events;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void process(long eventId) {
        if (!store.lockIfPending(eventId)) {
            return;
        }
        store.insertForAdmins(eventId);
        store.complete(eventId);
        events.publishEvent(new AdminNotificationsSaved(eventId));
    }
}
