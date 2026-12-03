package com.outpick.domain.place.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class VerificationReviewPolicy {
    private final JdbcTemplate jdbc;
    private final Clock placeClock;
    private static final Set<String> OPERATING=Set.of("operatingHours","restDays","contactPhone","feeInfo","openingPeriod","openingDate","closingDate","operationStatus","booking","restriction");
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
    @Transactional
    public void expire(){
        expireTable("place_price","price_id","PRICE","NULL",30);
        expireTable("place_detail_fact","fact_id","FACT","field_key",90);
        expireTable("place_operating_info","place_id","OPERATING","NULL",30);
    }
    private void expireTable(String table,String key,String kind,String field,int fallback){
        var now=LocalDateTime.now(placeClock);
        String expired="verification_status='VERIFIED' AND COALESCE(review_due_at,DATE_ADD(verified_at,INTERVAL "+fallback+" DAY))<=?";
        jdbc.queryForList("SELECT "+key+" FROM "+table+" WHERE "+expired+" FOR UPDATE", now);
        String checked=kind.equals("OPERATING")?"compared_at":"checked_at";
        String source=kind.equals("OPERATING")?"official_source_url":"source_url";
        jdbc.update("INSERT INTO place_verification_audit(place_id,entity_kind,entity_id,field_key,action,source_url,checked_at,verified_at,review_due_at,recorded_at) SELECT place_id,?,"+key+","+field+",'RECHECK_REQUIRED',"+source+","+checked+",verified_at,review_due_at,? FROM "+table+" WHERE "+expired,kind,now,now);
        jdbc.update("UPDATE "+table+" SET verification_status='NEEDS_REVIEW',verified_at=NULL WHERE "+expired,now);
    }
}
