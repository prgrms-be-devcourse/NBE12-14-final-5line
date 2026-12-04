package com.outpick.domain.presence;

import com.outpick.domain.place.repository.PlaceDetailRepository;
import com.outpick.domain.place.service.PlaceFilterService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.scheduling.annotation.Scheduled;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
class ViewLedger {
    private final NamedParameterJdbcTemplate sql;
    private final PlaceDetailRepository places;
    private final PresenceAccess access;
    private final Clock clock;
    private LocalDate today() { return LocalDate.now(clock.withZone(ZoneId.of("Asia/Seoul"))); }

    void requirePublished(long place) { places.requirePublished(place); }

    @Transactional
    public void visit(long place, String browser) {
        places.requirePublished(place);
        LocalDate day = today();
        var args = Map.of("place", place, "day", day, "digest", access.sign(day + "/" + browser));
        // A receipt and its counter commit together. Duplicate tabs acquire the same unique key.
        int inserted = sql.update("""
            INSERT IGNORE INTO place_view_receipt(view_day, place_id, browser_digest)
            VALUES (:day,:place,:digest)
            """, args);
        if (inserted == 1) sql.update("""
            INSERT INTO place_view_day(place_id, view_day, views) VALUES(:place,:day,1)
            ON DUPLICATE KEY UPDATE views = views + 1
            """, args);
    }

    record Stats(long placeId, String name, long today, long total, long favorites) {}
    Map<Long,Stats> stats(Set<Long> ids) {
        if (ids.isEmpty()) return Map.of();
        var args = Map.of("ids", ids, "day", today(), "cats", PlaceFilterService.PUBLIC_CATEGORIES,
                "types", PlaceFilterService.PUBLIC_ACTIVITY_TYPES);
        var rows = sql.query("""
            SELECT p.place_id,p.name,
              coalesce((SELECT views FROM place_view_day d WHERE d.place_id=p.place_id AND d.view_day=:day),0),
              coalesce((SELECT sum(views) FROM place_view_day d WHERE d.place_id=p.place_id),0),
              (SELECT count(*) FROM favorite f WHERE f.place_id=p.place_id)
            FROM place p WHERE p.place_id IN (:ids) AND p.publish_status=1 AND EXISTS (
              SELECT 1 FROM place_activity a JOIN activity_type t USING(activity_type_id)
              JOIN activity_category c USING(activity_category_id)
              WHERE a.place_id=p.place_id AND c.name IN (:cats) AND t.name IN (:types))
            """,args,(rs,i)->new Stats(rs.getLong(1),rs.getString(2),rs.getLong(3),rs.getLong(4),rs.getLong(5)));
        Map<Long,Stats> result = new HashMap<>();
        rows.forEach(r->result.put(r.placeId(),r));
        return result;
    }
    Map<String,Object> totals() {
        return sql.queryForMap("""
            SELECT coalesce(sum(CASE WHEN view_day=:day THEN views ELSE 0 END),0) AS today,
            coalesce(sum(views),0) AS total FROM place_view_day
            """, Map.of("day",today()));
    }
    @Scheduled(fixedDelayString="1h")
    public void expireReceipts() {
        sql.update("DELETE FROM place_view_receipt WHERE view_day < :day LIMIT 10000", Map.of("day",today()));
    }
}
