package com.outpick.domain.place.service;

import com.outpick.domain.place.repository.VerificationRecheckStore;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class VerificationReviewPolicy {
    private final JdbcTemplate jdbc;
    private final Clock placeClock;
    private final VerificationRecheckStore rechecks;
    private static final Set<String> OPERATING=Set.of("operatingHours","restDays","contactPhone","feeInfo","openingPeriod","openingDate","closingDate","operationStatus","booking","restriction");
    private static final String OPERATING_FIELDS = "'" + String.join("','", OPERATING) + "'";

    static final String FACT_REVIEW_DUE = "COALESCE(review_due_at, CASE WHEN field_key IN (" + OPERATING_FIELDS
            + ") THEN DATE_ADD(COALESCE(checked_at, verified_at), INTERVAL 30 DAY) "
            + "ELSE DATE_ADD(COALESCE(checked_at, verified_at), INTERVAL 90 DAY) END)";
    static final String PRICE_REVIEW_DUE = "COALESCE(review_due_at, DATE_ADD(COALESCE(checked_at, verified_at), INTERVAL 30 DAY))";
    static final String OPERATING_REVIEW_DUE = "COALESCE(review_due_at, DATE_ADD(COALESCE(compared_at, verified_at), INTERVAL 30 DAY))";
    public int days(String kind,String field){return kind.equals("PRICE")||kind.equals("OPERATING")||OPERATING.contains(field==null?"":field)?30:90;}
    public void requireRecentCheck(LocalDateTime checked,String kind,String field){
        var now=LocalDateTime.now(placeClock);
        if(checked==null||checked.isAfter(now.plusMinutes(5))||!checked.plusDays(days(kind,field)).isAfter(now))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"출처를 다시 확인하고 실제 확인 시각을 입력해 주세요.");
    }
    public void approved(long placeId,String kind,long id,String field,String source,LocalDateTime checked,long actor){
        requireRecentCheck(checked,kind,field);
        var now=LocalDateTime.now(placeClock);var due=checked.plusDays(days(kind,field));
        String table=kind.equals("PRICE")?"place_price":"place_detail_fact";
        String key=kind.equals("PRICE")?"price_id":"fact_id";
        jdbc.update("UPDATE "+table+" SET review_due_at=? WHERE "+key+"=?",due,id);
        jdbc.update("""
            INSERT INTO place_verification_audit(place_id,entity_kind,entity_id,field_key,action,actor_id,
              source_url,checked_at,verified_at,review_due_at,recorded_at) VALUES (?,?,?,?,'APPROVED',?,?,?,?,?,?)
            """,placeId,kind,id,field,actor,source,checked,now,due,now);
        closeRecheck(kind, id);
    }

    public void closeRecheck(String kind, long id) {
        rechecks.close(kind, id, LocalDateTime.now(placeClock));
    }

    public void requireUnexpiredValidity(LocalDate validUntil) {
        if (validUntil != null && validUntil.isBefore(LocalDate.now(placeClock))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "적용 기간이 지난 안내입니다. 새 적용 기간을 확인하거나 제외해 주세요.");
        }
    }
    /** 같은 운영 항목을 다시 승인할 때 이전 확인값이 만료 뒤에 되살아나지 않게 한다. */
    public void supersedeOperatingFacts(long placeId, String field, long actor) {
        var now = LocalDateTime.now(placeClock);
        String affected = "place_id=? AND field_key=? AND verification_status='VERIFIED'";
        jdbc.queryForList("SELECT fact_id FROM place_detail_fact WHERE " + affected + " FOR UPDATE", placeId, field);
        jdbc.update("""
                INSERT INTO place_verification_audit(place_id,entity_kind,entity_id,field_key,action,actor_id,
                    source_url,checked_at,verified_at,review_due_at,recorded_at)
                SELECT place_id,'FACT',fact_id,field_key,'SUPERSEDED',?,source_url,checked_at,verified_at,review_due_at,?
                FROM place_detail_fact WHERE
                """ + affected, actor, now, placeId, field);
        jdbc.update("UPDATE place_detail_fact SET verification_status='NEEDS_REVIEW',verified_at=NULL,review_due_at=? WHERE "
                + affected, now, placeId, field);
    }

    /** 원문 요금의 변경이 확인되면 현재 및 이후의 구조화 요금을 재확인 대상으로 되돌린다. */
    public void recheckPricesForChangedFee(long placeId, long actor) {
        var now = LocalDateTime.now(placeClock);
        String affected = """
                place_id=? AND verification_status='VERIFIED' AND price_kind='ADMISSION'
                AND (valid_until IS NULL OR valid_until >= ?)
                """;
        var today = now.toLocalDate();
        jdbc.queryForList("SELECT price_id FROM place_price WHERE " + affected + " FOR UPDATE", placeId, today);
        jdbc.update("""
                INSERT INTO place_verification_audit(place_id,entity_kind,entity_id,action,actor_id,
                    source_url,checked_at,verified_at,review_due_at,recorded_at)
                SELECT place_id,'PRICE',price_id,'FEE_CHANGED',?,source_url,checked_at,verified_at,review_due_at,?
                FROM place_price WHERE
                """ + affected, actor, now, placeId, today);
        jdbc.update("UPDATE place_price SET verification_status='NEEDS_REVIEW',verified_at=NULL,review_due_at=? WHERE "
                + affected, now, placeId, today);
    }

    @Scheduled(fixedDelayString="${app.verification.sweep-delay-ms:3600000}",initialDelayString="${app.verification.sweep-delay-ms:3600000}")
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void expire() {
        var now = LocalDateTime.now(placeClock);
        scanExpired("place_operating_info", "place_id", "OPERATING", """
                NULL AS field_key, NULL AS label, NULL AS previous_value, official_source_url AS source_url,
                compared_at AS checked_at, NULL AS valid_until, NULL AS scope_key,
                """, OPERATING_REVIEW_DUE, false, now);
        scanExpired("place_detail_fact", "fact_id", "FACT", """
                field_key, NULL AS label,
                CASE WHEN JSON_TYPE(value_json) = 'STRING' THEN JSON_UNQUOTE(value_json) END AS previous_value,
                source_url, checked_at, valid_until, NULL AS scope_key,
                """, FACT_REVIEW_DUE, true, now);
        scanExpired("place_price", "price_id", "PRICE", """
                NULL AS field_key, COALESCE(ticket_name, price_kind) AS label,
                CASE WHEN free_of_charge THEN '무료'
                     WHEN amount_krw IS NOT NULL THEN CONCAT(amount_krw, '원') END AS previous_value,
                source_url, checked_at, valid_until,
                """ + VerificationRecheckStore.priceScope("place_price") + " AS scope_key,", PRICE_REVIEW_DUE, true, now);
    }

    private void scanExpired(String table, String key, String kind, String fields, String deadline,
                             boolean hasValidity, LocalDateTime now) {
        String expiresByValidity = hasValidity ? " OR valid_until < ?" : "";
        Object[] params = hasValidity ? new Object[]{now, now.toLocalDate()} : new Object[]{now};
        var rows = jdbc.query("SELECT " + key + " AS id, place_id, verified_at, " + fields
                + deadline + " AS effective_due FROM " + table
                + " WHERE verification_status = 'VERIFIED' AND (" + deadline + " <= ?" + expiresByValidity + ")"
                + " ORDER BY " + key + " FOR UPDATE", (row, n) -> new VerificationRecheckStore.Expired(
                row.getLong("id"), row.getLong("place_id"), row.getString("field_key"), row.getString("label"),
                row.getString("previous_value"), row.getString("source_url"),
                row.getObject("checked_at", LocalDateTime.class), row.getObject("verified_at", LocalDateTime.class),
                row.getObject("effective_due", LocalDateTime.class), row.getObject("valid_until", LocalDate.class),
                row.getString("scope_key")), params);
        for (var row : rows) {
            int changed = jdbc.update("UPDATE " + table + " SET verification_status = 'NEEDS_REVIEW', verified_at = NULL WHERE "
                    + key + " = ? AND verification_status = 'VERIFIED'", row.id());
            if (changed == 1) rechecks.open(kind, row, now);
        }
    }
}
