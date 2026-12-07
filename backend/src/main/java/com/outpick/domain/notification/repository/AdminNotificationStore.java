package com.outpick.domain.notification.repository;

import com.outpick.domain.member.entity.MemberRole;
import com.outpick.domain.notification.dto.AdminNotificationPageResponse.Item;
import com.outpick.domain.notification.dto.NotificationReadResponse;
import com.outpick.domain.place.dto.VerificationRecheckReason;
import com.outpick.domain.place.entity.PlacePublishStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class AdminNotificationStore {
    private final JdbcTemplate jdbc;

    public void recordOperatingReview(long placeId) {
        recordEvent("OPERATING_REVIEW", placeId);
    }

    public void recordPlaceReport(long reportId) {
        recordEvent("PLACE_REPORT", reportId);
    }

    public void recordEvidenceRecheck(long auditId, long placeId) {
        jdbc.update("""
                INSERT INTO admin_notification_event (event_type, target_id)
                SELECT 'EVIDENCE_RECHECK', ? FROM place WHERE place_id = ? AND publish_status = ?
                """, auditId, placeId, PlacePublishStatus.PUBLISHED.getCode());
    }

    private void recordEvent(String eventType, long targetId) {
        jdbc.update("""
                INSERT INTO admin_notification_event (event_type, target_id)
                VALUES (?, ?)
                """, eventType, targetId);
    }

    public List<Long> findPendingIdsAfter(long afterId, int limit) {
        return jdbc.queryForList("""
                SELECT event_id FROM admin_notification_event
                WHERE task_status = 'PENDING' AND event_id > ?
                ORDER BY event_id LIMIT ?
                """, Long.class, afterId, limit);
    }

    public boolean lockIfPending(long eventId) {
        return !jdbc.queryForList("""
                SELECT event_id FROM admin_notification_event
                WHERE event_id = ? AND task_status = 'PENDING' FOR UPDATE
                """, Long.class, eventId).isEmpty();
    }

    public void insertForAdmins(long eventId) {
        jdbc.update("""
                INSERT INTO admin_notification (event_id, recipient_user_id)
                SELECT ?, user_id FROM `user` WHERE role = ? AND status = 'ACTIVE'
                ON DUPLICATE KEY UPDATE notification_id = admin_notification.notification_id
                """, eventId, MemberRole.ADMIN.name());
    }

    public void complete(long eventId) {
        jdbc.update("""
                UPDATE admin_notification_event SET task_status = 'COMPLETED', processed_at = CURRENT_TIMESTAMP(6)
                WHERE event_id = ?
                """, eventId);
    }

    public long findLatestNotificationId(long adminId) {
        return jdbc.queryForObject("""
                SELECT COALESCE(MAX(notification_id), 0) FROM admin_notification WHERE recipient_user_id = ?
                """, Long.class, adminId);
    }

    public List<Long> findNotificationIdsAfter(long adminId, long afterId, int limit) {
        return jdbc.queryForList("""
                SELECT notification_id FROM admin_notification
                WHERE recipient_user_id = ? AND notification_id > ?
                ORDER BY notification_id LIMIT ?
                """, Long.class, adminId, afterId, limit);
    }

    public List<Recipient> findRecipientsWithoutEmailJob(long eventId) {
        return jdbc.query("""
                SELECT n.recipient_user_id, n.notification_id
                FROM admin_notification n
                WHERE n.event_id = ? AND NOT EXISTS (
                    SELECT 1 FROM admin_notification_email_job j WHERE j.notification_id = n.notification_id
                )
                """, (row, index) -> new Recipient(row.getLong("recipient_user_id"), row.getLong("notification_id")), eventId);
    }

    public record Recipient(long adminId, long notificationId) {
    }

    public List<Item> findInbox(long adminId, boolean unreadOnly, Long beforeId, int limit) {
        return jdbc.query("""
                SELECT n.notification_id, e.event_type, e.target_id, p.name, n.created_at, n.read_at,
                       a.recorded_at AS recheck_at, a.review_due_at, a.valid_until
                FROM admin_notification n
                JOIN admin_notification_event e ON e.event_id = n.event_id
                LEFT JOIN correction_request r ON e.event_type = 'PLACE_REPORT' AND r.correction_request_id = e.target_id
                LEFT JOIN place_verification_audit a ON e.event_type = 'EVIDENCE_RECHECK' AND a.audit_id = e.target_id
                LEFT JOIN place p ON p.place_id = CASE WHEN e.event_type = 'OPERATING_REVIEW' THEN e.target_id
                     WHEN e.event_type = 'EVIDENCE_RECHECK' THEN a.place_id ELSE r.place_id END
                WHERE n.recipient_user_id = ? AND (? = FALSE OR n.read_at IS NULL)
                  AND (? IS NULL OR n.notification_id < ?)
                ORDER BY n.notification_id DESC LIMIT ?
                """, (row, index) -> new Item(row.getLong("notification_id"), row.getString("event_type"),
                row.getLong("target_id"), row.getString("name"), row.getObject("created_at", LocalDateTime.class),
                row.getObject("read_at", LocalDateTime.class), VerificationRecheckReason.describe(
                row.getObject("recheck_at", LocalDateTime.class), row.getObject("review_due_at", LocalDateTime.class),
                row.getObject("valid_until", LocalDate.class))), adminId, unreadOnly, beforeId, beforeId, limit);
    }

    public boolean hasUnread(long adminId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS(SELECT 1 FROM admin_notification WHERE recipient_user_id = ? AND read_at IS NULL)
                """, Boolean.class, adminId));
    }

    public Optional<NotificationReadResponse> findForReadUpdate(long adminId, long notificationId) {
        return jdbc.query("""
                SELECT notification_id, read_at FROM admin_notification
                WHERE recipient_user_id = ? AND notification_id = ? FOR UPDATE
                """, (row, index) -> new NotificationReadResponse(row.getLong("notification_id"),
                row.getObject("read_at", LocalDateTime.class)), adminId, notificationId).stream().findFirst();
    }

    public void updateReadAt(long adminId, long notificationId, LocalDateTime readAt) {
        jdbc.update("""
                UPDATE admin_notification SET read_at = ?
                WHERE recipient_user_id = ? AND notification_id = ? AND read_at IS NULL
                """, readAt, adminId, notificationId);
    }

    public int updateAllUnread(long adminId, LocalDateTime readAt) {
        return jdbc.update("""
                UPDATE admin_notification SET read_at = ?
                WHERE recipient_user_id = ? AND read_at IS NULL
                """, readAt, adminId);
    }
}
