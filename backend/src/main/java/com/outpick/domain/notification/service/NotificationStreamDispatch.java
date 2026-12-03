package com.outpick.domain.notification.service;

import com.outpick.domain.notification.repository.AdminNotificationStore;
import com.outpick.domain.notification.repository.NotificationStore;
import com.outpick.domain.notification.service.NotificationStreamService.Channel;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationStreamDispatch {
    private final NotificationStore notificationStore;
    private final AdminNotificationStore adminNotificationStore;
    private final NotificationStreamService notificationStreamService;
    private final ThreadPoolExecutor dispatcher = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(256), Thread.ofPlatform().daemon().name("notification-dispatch").factory());

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onNotificationsSaved(NotificationsSaved event) {
        submit(Channel.MEMBER, () -> {
            for (var recipient : notificationStore.findRecipientsForEvent(event.eventId())) {
                notificationStreamService.sendNotification(Channel.MEMBER, recipient.memberId(), recipient.notificationId());
            }
        });
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onAdminNotificationsSaved(AdminNotificationsSaved event) {
        submit(Channel.ADMIN, () -> {
            for (var recipient : adminNotificationStore.findRecipientsWithoutEmailJob(event.eventId())) {
                notificationStreamService.sendNotification(Channel.ADMIN, recipient.adminId(), recipient.notificationId());
            }
        });
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void onAdminWorkChanged(AdminWorkChanged event) {
        submit(Channel.ADMIN, () -> notificationStreamService.sendAdminWorkChanged(event));
    }

    private void submit(Channel channel, Runnable task) {
        try {
            dispatcher.execute(() -> {
                try {
                    task.run();
                } catch (RuntimeException exception) {
                    log.warn("실시간 알림 전송 준비 실패. channel={}", channel, exception);
                    notificationStreamService.reconnectAfterDispatchFailure(channel);
                }
            });
        } catch (RejectedExecutionException exception) {
            log.warn("실시간 알림 전송 대기열 등록 실패. channel={}", channel);
            notificationStreamService.reconnectAfterDispatchFailure(channel);
        }
    }

    @PreDestroy
    void stopDispatcher() {
        dispatcher.shutdownNow();
    }

    public record NotificationsSaved(long eventId) {
    }

    public record AdminNotificationsSaved(long eventId) {
    }
}
