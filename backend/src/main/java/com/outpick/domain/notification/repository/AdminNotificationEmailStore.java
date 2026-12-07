package com.outpick.domain.notification.repository;

import com.outpick.domain.place.dto.VerificationRecheckReason;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class AdminNotificationEmailStore {
    private final JdbcTemplate jdbc;

    public void enqueue(long notificationId) {
        jdbc.update("""
                INSERT INTO admin_notification_email_job (notification_id) VALUES (?)
                ON DUPLICATE KEY UPDATE notification_id = admin_notification_email_job.notification_id
                """, notificationId);
    }

    public List<Job> findDue(int limit) {
        return jdbc.query("""
                SELECT notification_id, attempts FROM admin_notification_email_job
                WHERE available_at <= CURRENT_TIMESTAMP(6)
                ORDER BY available_at, notification_id LIMIT ?
                """, (row, index) -> new Job(row.getLong("notification_id"), row.getInt("attempts")), limit);
    }

    public boolean claim(Job job) {
        return jdbc.update("""
                UPDATE admin_notification_email_job
                SET status = 'SENDING', attempts = attempts + 1,
                    available_at = TIMESTAMPADD(MINUTE, 5, CURRENT_TIMESTAMP(6))
                WHERE notification_id = ? AND attempts = ? AND available_at <= CURRENT_TIMESTAMP(6)
                """, job.notificationId(), job.attempts()) == 1;
    }

    public Optional<MailTarget> findActiveTarget(long notificationId) {
        return jdbc.query("""
                SELECT u.email, e.event_type, e.target_id, p.name, a.recorded_at AS recheck_at, a.review_due_at, a.valid_until
                FROM admin_notification n
                JOIN `user` u ON u.user_id = n.recipient_user_id
                JOIN admin_notification_event e ON e.event_id = n.event_id
                LEFT JOIN correction_request r ON e.event_type = 'PLACE_REPORT' AND r.correction_request_id = e.target_id
                LEFT JOIN place_verification_audit a ON e.event_type = 'EVIDENCE_RECHECK' AND a.audit_id = e.target_id
                LEFT JOIN place p ON p.place_id = CASE WHEN e.event_type = 'OPERATING_REVIEW' THEN e.target_id
                     WHEN e.event_type = 'EVIDENCE_RECHECK' THEN a.place_id ELSE r.place_id END
                WHERE n.notification_id = ? AND u.role = 'ADMIN' AND u.status = 'ACTIVE'
                """, (row, index) -> new MailTarget(row.getString("email"), row.getString("event_type"),
                row.getLong("target_id"), row.getString("name"), VerificationRecheckReason.describe(
                row.getObject("recheck_at", LocalDateTime.class), row.getObject("review_due_at", LocalDateTime.class),
                row.getObject("valid_until", LocalDate.class))), notificationId).stream().findFirst();
    }

    public void finish(Job job, Outcome outcome) {
        jdbc.update("""
                UPDATE admin_notification_email_job
                SET status = ?,
                    available_at = CASE WHEN ? = 'PENDING' THEN TIMESTAMPADD(MINUTE, 1, CURRENT_TIMESTAMP(6)) ELSE NULL END,
                    sent_at = CASE WHEN ? = 'SENT' THEN CURRENT_TIMESTAMP(6) ELSE NULL END
                WHERE notification_id = ? AND attempts = ? AND status = 'SENDING'
                """, outcome.name(), outcome.name(), outcome.name(), job.notificationId(), job.attempts() + 1);
    }

    public void failExpired(Job job) {
        jdbc.update("""
                UPDATE admin_notification_email_job
                SET status = 'FAILED', available_at = NULL
                WHERE notification_id = ? AND attempts = ? AND status = 'SENDING'
                  AND available_at <= CURRENT_TIMESTAMP(6)
                """, job.notificationId(), job.attempts());
    }

    public enum Outcome { PENDING, SENT, FAILED, SKIPPED }

    public record Job(long notificationId, int attempts) {
    }

    public record MailTarget(String email, String eventType, long targetId, String placeName, String recheckReason) {
    }
}
