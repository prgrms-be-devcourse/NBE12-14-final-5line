package com.outpick.domain.notification.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AdminNotificationPageResponse(List<Item> items, Long nextBeforeId) {
    public record Item(long notificationId, String eventType, long targetId, String placeName,
                       LocalDateTime createdAt, LocalDateTime readAt, String recheckReason) {}
}
