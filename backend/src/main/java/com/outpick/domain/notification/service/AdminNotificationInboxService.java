package com.outpick.domain.notification.service;

import com.outpick.domain.member.entity.MemberRole;
import com.outpick.domain.member.service.MemberService;
import com.outpick.domain.notification.dto.AdminNotificationPageResponse;
import com.outpick.domain.notification.dto.NotificationBulkReadResponse;
import com.outpick.domain.notification.dto.NotificationReadResponse;
import com.outpick.domain.notification.dto.NotificationUnreadStatusResponse;
import com.outpick.domain.notification.exception.NotificationErrorCode;
import com.outpick.domain.notification.repository.AdminNotificationStore;
import com.outpick.domain.place.entity.PlaceReport;
import com.outpick.domain.place.repository.PlaceReportRepository;
import com.outpick.domain.place.repository.VerificationRecheckStore;
import com.outpick.domain.place.service.AdminOperatingChangeService;
import com.outpick.global.error.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminNotificationInboxService {
    private final MemberService members;
    private final AdminNotificationStore store;
    private final AdminOperatingChangeService operatingChanges;
    private final PlaceReportRepository reports;
    private final VerificationRecheckStore rechecks;
    private final Clock placeClock;

    public AdminNotificationPageResponse list(long adminId, boolean unreadOnly, Long beforeId, int size) {
        requireAdmin(adminId);
        var items = store.findInbox(adminId, unreadOnly, beforeId, size + 1);
        if (items.size() <= size) return new AdminNotificationPageResponse(items, null);
        var page = items.subList(0, size);
        return new AdminNotificationPageResponse(page, page.getLast().notificationId());
    }

    public NotificationUnreadStatusResponse unreadStatus(long adminId) {
        requireAdmin(adminId);
        return new NotificationUnreadStatusResponse(store.hasUnread(adminId));
    }

    @Transactional
    public NotificationReadResponse markRead(long adminId, long notificationId) {
        requireAdmin(adminId);
        var item = store.findForReadUpdate(adminId, notificationId).orElseThrow(() ->
                new BusinessException(NotificationErrorCode.NOTIFICATION_NOT_FOUND.getErrorCode()));
        if (item.readAt() != null) return item;
        var readAt = currentReadTime();
        store.updateReadAt(adminId, notificationId, readAt);
        return new NotificationReadResponse(notificationId, readAt);
    }

    @Transactional
    public NotificationBulkReadResponse markAllRead(long adminId) {
        requireAdmin(adminId);
        return new NotificationBulkReadResponse(store.updateAllUnread(adminId, currentReadTime()));
    }

    public WorkCounts workCounts(long adminId) {
        requireAdmin(adminId);
        return new WorkCounts(operatingChanges.countPendingPlaces(), reports.countByStatus(PlaceReport.Status.PENDING),
                rechecks.countPending());
    }

    private void requireAdmin(long adminId) {
        if (members.findActiveMember(adminId).getRole() != MemberRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "운영자만 이용할 수 있습니다.");
        }
    }

    private LocalDateTime currentReadTime() {
        return LocalDateTime.now(placeClock).truncatedTo(ChronoUnit.MICROS);
    }

    public record WorkCounts(long operatingReviewPlaces, long placeReports, long evidenceRecheckItems) {}
}
