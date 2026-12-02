package com.outpick.domain.notification.repository;

import com.outpick.domain.member.entity.MemberRole;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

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
}
