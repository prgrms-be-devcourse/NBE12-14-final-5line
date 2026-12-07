package com.outpick.domain.place.repository;

import com.outpick.domain.notification.repository.AdminNotificationStore;
import com.outpick.domain.place.entity.PlacePublishStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class VerificationRecheckStore {
    private final JdbcTemplate jdbc;
    private final AdminNotificationStore notifications;

    private static final String PENDING = """
            FROM place_verification_audit a
            JOIN place p ON p.place_id = a.place_id AND p.publish_status = ?
            LEFT JOIN place_price pr ON a.entity_kind = 'PRICE' AND pr.price_id = a.entity_id
            LEFT JOIN place_detail_fact f ON a.entity_kind = 'FACT' AND f.fact_id = a.entity_id
            LEFT JOIN place_operating_info o ON a.entity_kind = 'OPERATING' AND o.place_id = a.entity_id
            WHERE a.action = 'RECHECK_REQUIRED' AND a.resolved_at IS NULL
              AND COALESCE(pr.verification_status, f.verification_status, o.verification_status) = 'NEEDS_REVIEW'
              AND NOT EXISTS (SELECT 1 FROM place_verification_audit newer
                  WHERE newer.entity_kind = a.entity_kind AND newer.entity_id = a.entity_id
                    AND newer.audit_id > a.audit_id)
            """;

    public record Expired(long id, long placeId, String fieldKey, String label, String previousValue,
                          String sourceUrl, LocalDateTime checkedAt, LocalDateTime verifiedAt,
                          LocalDateTime reviewDueAt, LocalDate validUntil, String scopeKey) {}

    public record Task(long id, long placeId, String placeName, String homepage, String kind, long entityId, String fieldKey,
                       String label, String previousValue, String sourceUrl, LocalDateTime checkedAt,
                       LocalDateTime reviewDueAt, LocalDate validUntil, PriceConditions priceConditions) {}

    public record PriceConditions(String ageBand, String dayType, String seasonLabel, Integer durationMinutes,
                                  Integer useCount, Integer passengerCount, String priceUnit, String equipmentType) {}

    public record TaskPage(List<Task> tasks, Long nextBeforeId) {}

    private record TaskAtPlaceCursor(Task task, long cursor) {}

    public record Previous(String kind, String fieldKey, String label, String value, String sourceUrl,
                           LocalDateTime checkedAt, String scopeKey) {}

    /** Uses the same dimensions as the normal-price view to recognize a valid replacement. */
    public static String priceScope(String alias) {
        return """
                SHA2(CAST(JSON_ARRAY(
                    @.price_kind, @.age_band, @.day_type, @.season_label, @.ticket_name, @.price_type,
                    @.price_unit, @.duration_minutes, @.use_count, @.passenger_count, @.equipment_type,
                    @.equipment_included, @.mandatory_extra_cost, @.residency_condition, @.additional_conditions
                ) AS CHAR), 256)
                """.replace("@", alias);
    }

    public void open(String kind, Expired row, LocalDateTime now) {
        jdbc.update("""
                INSERT INTO place_verification_audit(place_id, entity_kind, entity_id, field_key, action,
                    source_url, checked_at, verified_at, review_due_at, recorded_at, valid_until,
                    previous_value, recheck_label, scope_key)
                VALUES (?,?,?,?,'RECHECK_REQUIRED',?,?,?,?,?,?,?,?,?)
                """, row.placeId(), kind, row.id(), row.fieldKey(), row.sourceUrl(), row.checkedAt(),
                row.verifiedAt(), row.reviewDueAt(), now, row.validUntil(), row.previousValue(), row.label(), row.scopeKey());
        long auditId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        notifications.recordEvidenceRecheck(auditId, row.placeId());
    }

    public long countPending() {
        return jdbc.queryForObject("SELECT COUNT(*) " + PENDING, Long.class, PlacePublishStatus.PUBLISHED.getCode());
    }

    public TaskPage pending(Long targetId, Long beforeId, int size) {
        var rows = jdbc.query("""
                WITH pending_tasks AS (
                    SELECT a.audit_id, a.place_id, p.name AS place_name, p.homepage, a.entity_kind, a.entity_id, a.field_key,
                           COALESCE(a.recheck_label, pr.ticket_name, pr.price_kind) AS recheck_label,
                           a.previous_value, a.source_url, a.checked_at, a.review_due_at, a.valid_until,
                           pr.age_band, pr.day_type, pr.season_label, pr.duration_minutes, pr.use_count,
                           pr.passenger_count, pr.price_unit, pr.equipment_type
                """ + PENDING + """
                      AND (? IS NULL OR a.audit_id = ?)
                ), page_places AS (
                    SELECT place_id, MAX(audit_id) AS cursor_id FROM pending_tasks
                    GROUP BY place_id
                    HAVING (? IS NULL OR MAX(audit_id) < ?)
                    ORDER BY cursor_id DESC LIMIT ?
                )
                SELECT pending_tasks.*, page_places.cursor_id
                FROM pending_tasks JOIN page_places USING (place_id)
                ORDER BY page_places.cursor_id DESC, pending_tasks.audit_id DESC
                """, (row, n) -> {
            String kind = row.getString("entity_kind");
            var price = "PRICE".equals(kind) ? new PriceConditions(row.getString("age_band"), row.getString("day_type"),
                    row.getString("season_label"), row.getObject("duration_minutes", Integer.class),
                    row.getObject("use_count", Integer.class), row.getObject("passenger_count", Integer.class),
                    row.getString("price_unit"), row.getString("equipment_type")) : null;
            var task = new Task(row.getLong("audit_id"), row.getLong("place_id"), row.getString("place_name"),
                    row.getString("homepage"), kind, row.getLong("entity_id"), row.getString("field_key"), row.getString("recheck_label"),
                    row.getString("previous_value"), row.getString("source_url"), row.getObject("checked_at", LocalDateTime.class),
                    row.getObject("review_due_at", LocalDateTime.class), row.getObject("valid_until", LocalDate.class), price);
            return new TaskAtPlaceCursor(task, row.getLong("cursor_id"));
        }, PlacePublishStatus.PUBLISHED.getCode(), targetId, targetId, beforeId, beforeId, size + 1);
        var cursors = rows.stream().map(TaskAtPlaceCursor::cursor).distinct().toList();
        Long next = cursors.size() > size ? cursors.get(size - 1) : null;
        return new TaskPage(rows.stream().filter(row -> next == null || row.cursor() >= next)
                .map(TaskAtPlaceCursor::task).toList(), next);
    }

    public List<Previous> previousForPlace(long placeId) {
        return jdbc.query("""
                SELECT a.entity_kind, a.field_key, COALESCE(a.recheck_label, pr.ticket_name, pr.price_kind) AS label,
                       a.previous_value, a.source_url, a.checked_at, a.scope_key
                """ + PENDING + """
                  AND a.place_id = ? AND (a.entity_kind <> 'PRICE' OR pr.price_basis = 'NORMAL')
                ORDER BY a.audit_id DESC
                """, (row, n) -> new Previous(row.getString("entity_kind"), row.getString("field_key"),
                row.getString("label"), row.getString("previous_value"), row.getString("source_url"),
                row.getObject("checked_at", LocalDateTime.class), row.getString("scope_key")),
                PlacePublishStatus.PUBLISHED.getCode(), placeId);
    }

    public void close(String kind, long entityId, LocalDateTime now) {
        jdbc.update("""
                UPDATE place_verification_audit SET resolved_at = ?
                WHERE entity_kind = ? AND entity_id = ? AND action = 'RECHECK_REQUIRED' AND resolved_at IS NULL
                """, now, kind, entityId);
    }

    public boolean closeLegacy(long taskId, LocalDateTime now) {
        return jdbc.update("""
                UPDATE place_verification_audit SET resolved_at = ?
                WHERE audit_id = ? AND entity_kind = 'OPERATING' AND action = 'RECHECK_REQUIRED' AND resolved_at IS NULL
                """, now, taskId) == 1;
    }
}
