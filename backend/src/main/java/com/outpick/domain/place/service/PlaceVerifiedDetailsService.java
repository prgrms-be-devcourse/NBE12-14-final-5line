package com.outpick.domain.place.service;

import com.outpick.domain.place.dto.PlaceVerifiedDetailsResponse;
import com.outpick.domain.place.repository.PlaceDetailRepository;
import com.outpick.domain.place.repository.VerificationRecheckStore;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlaceVerifiedDetailsService {
    private static final Set<String> OPERATING_KEYS = Set.of("operatingHours", "restDays", "openingDate",
            "closingDate", "operationStatus", "publicHours", "weeklyClosure", "seasonStart", "seasonEnd", "contactPhone", "feeInfo", "openingPeriod", "booking", "restriction");
    private final PlaceDetailRepository places;
    private final JdbcTemplate jdbc;
    private final Clock placeClock;
    private final PlaceCanonicalResolver canonicalResolver;
    private final VerificationRecheckStore rechecks;
    private final JsonMapper json = JsonMapper.builder().build();

    public PlaceVerifiedDetailsResponse get(long placeId) {
        return get(placeId, LocalDate.now(placeClock));
    }

    public PlaceVerifiedDetailsResponse get(long placeId, LocalDate visitDate) {
        placeId = canonicalResolver.resolve(placeId);
        places.requirePublished(placeId);
        return getForPublishedOn(placeId, visitDate);
    }

    /** Caller has already verified the place is published. */
    public PlaceVerifiedDetailsResponse getForPublished(long placeId) {
        return getForPublishedOn(placeId, LocalDate.now(placeClock));
    }

    /** Allows cost estimates for a future visit without treating today's price as a future price. */
    public PlaceVerifiedDetailsResponse getForPublishedOn(long placeId, LocalDate visitDate) {
        LocalDate today = LocalDate.now(placeClock);
        LocalDateTime now = LocalDateTime.now(placeClock);
        List<PlaceVerifiedDetailsResponse.Fact> facts = jdbc.query("""
                SELECT field_key, value_json, source_kind, source_url, checked_at, verified_at, valid_from, valid_until
                FROM place_detail_fact
                WHERE place_id = ? AND verification_status = 'VERIFIED' AND verified_at IS NOT NULL
                  AND %s > ?
                  AND (valid_from IS NULL OR valid_from <= ?)
                  AND (valid_until IS NULL OR valid_until >= ?)
                ORDER BY field_key,
                  CASE source_kind WHEN 'OFFICIAL_WEBSITE' THEN 0 WHEN 'OFFICIAL_PUBLIC_DATA' THEN 1
                    WHEN 'OFFICIAL_TOURISM_ARTICLE' THEN 2 WHEN 'TOUR_API' THEN 3 ELSE 4 END,
                  verified_at DESC, fact_id DESC
                """.formatted(VerificationReviewPolicy.FACT_REVIEW_DUE), (rs, n) -> new PlaceVerifiedDetailsResponse.Fact(
                rs.getString("field_key"), json.readTree(rs.getString("value_json")),
                rs.getString("source_kind"), rs.getString("source_url"),
                rs.getTimestamp("checked_at") == null ? null : rs.getTimestamp("checked_at").toLocalDateTime(),
                rs.getTimestamp("verified_at").toLocalDateTime(),
                rs.getDate("valid_from") == null ? null : rs.getDate("valid_from").toLocalDate(),
                rs.getDate("valid_until") == null ? null : rs.getDate("valid_until").toLocalDate()),
                placeId, now, today, today);
        List<ScopedPrice> prices = jdbc.query("""
                SELECT price_kind, age_band, day_type, season_label, amount_krw, free_of_charge,
                       ticket_name, price_type, price_unit, duration_minutes, use_count, passenger_count,
                       equipment_type, equipment_included, mandatory_extra_cost, residency_condition,
                       raw_price_text, additional_conditions, source_kind, source_url, checked_at, verified_at, valid_from, valid_until,
                       %s AS scope_key
                FROM place_price
                WHERE place_id = ? AND verification_status = 'VERIFIED' AND verified_at IS NOT NULL
                  AND %s > ?
                  AND price_basis = 'NORMAL'
                  AND (valid_from IS NULL OR valid_from <= ?)
                  AND (valid_until IS NULL OR valid_until >= ?)
                  AND (season_label IS NULL OR (valid_from IS NOT NULL AND valid_until IS NOT NULL))
                  AND (? = 0 OR (valid_from IS NOT NULL AND valid_until IS NOT NULL))
                ORDER BY price_kind, day_type, age_band, season_label,
                  CASE source_kind WHEN 'OFFICIAL_WEBSITE' THEN 0 WHEN 'OFFICIAL_PUBLIC_DATA' THEN 1
                    WHEN 'OFFICIAL_TOURISM_ARTICLE' THEN 2 WHEN 'TOUR_API' THEN 3 ELSE 4 END,
                  verified_at DESC, price_id DESC
                """.formatted(VerificationRecheckStore.priceScope("place_price"), VerificationReviewPolicy.PRICE_REVIEW_DUE),
                (rs, n) -> new ScopedPrice(rs.getString("scope_key"), new PlaceVerifiedDetailsResponse.Price(
                rs.getString("price_kind"), rs.getString("age_band"), rs.getString("day_type"),
                rs.getString("season_label"), (Integer) rs.getObject("amount_krw"), rs.getBoolean("free_of_charge"),
                rs.getString("source_kind"), rs.getString("source_url"),
                rs.getTimestamp("checked_at") == null ? null : rs.getTimestamp("checked_at").toLocalDateTime(),
                rs.getTimestamp("verified_at").toLocalDateTime(),
                rs.getDate("valid_from") == null ? null : rs.getDate("valid_from").toLocalDate(),
                rs.getDate("valid_until") == null ? null : rs.getDate("valid_until").toLocalDate(),
                rs.getString("ticket_name"), rs.getString("price_type"), rs.getString("price_unit"),
                (Integer) rs.getObject("duration_minutes"), (Integer) rs.getObject("use_count"),
                (Integer) rs.getObject("passenger_count"), rs.getString("equipment_type"),
                (Boolean) rs.getObject("equipment_included"), (Boolean) rs.getObject("mandatory_extra_cost"),
                rs.getString("residency_condition"), rs.getString("raw_price_text"),
                rs.getString("additional_conditions") == null ? null : json.readTree(rs.getString("additional_conditions")))),
                placeId, now, visitDate, visitDate, visitDate.isAfter(today) ? 1 : 0);
        List<String> tags = jdbc.query("""
                SELECT DISTINCT tag FROM place_tag
                WHERE place_id = ? AND verification_status = 'VERIFIED' AND verified_at IS NOT NULL
                  AND (valid_from IS NULL OR valid_from <= ?)
                  AND (valid_until IS NULL OR valid_until >= ?)
                ORDER BY tag
                """, (rs,n) -> rs.getString(1), placeId, today, today);
        Map<String,tools.jackson.databind.JsonNode> operating = new LinkedHashMap<>();
        Map<String,tools.jackson.databind.JsonNode> activityDetails = new LinkedHashMap<>();
        for (var fact : facts) {
            if (OPERATING_KEYS.contains(fact.fieldKey())) operating.putIfAbsent(fact.fieldKey(), fact.value());
            else activityDetails.putIfAbsent(fact.fieldKey(), fact.value());
        }
        Map<String,PlaceVerifiedDetailsResponse.Price> bestPrices = new LinkedHashMap<>();
        for (var price : prices) {
            bestPrices.putIfAbsent(price.scopeKey(), price.price());
        }
        var hints = visitDate.equals(today) ? recheckHints(placeId, now, bestPrices.keySet()) : List.<PlaceVerifiedDetailsResponse.RecheckHint>of();
        return new PlaceVerifiedDetailsResponse(placeId, visitDate, operating, activityDetails, tags, facts,
                List.copyOf(bestPrices.values()), hints);
    }

    private List<PlaceVerifiedDetailsResponse.RecheckHint> recheckHints(long placeId, LocalDateTime now, Set<String> validPriceScopes) {
        // A public request can arrive after a deadline but before the next scheduler run.
        var expired = jdbc.query("""
                SELECT 'FACT' AS kind, field_key, NULL AS label,
                       CASE WHEN JSON_TYPE(value_json) = 'STRING' THEN JSON_UNQUOTE(value_json) END AS previous_value,
                       source_url, checked_at, NULL AS scope_key
                FROM place_detail_fact WHERE place_id = ? AND verification_status = 'VERIFIED'
                  AND (%s <= ? OR valid_until < ?)
                UNION ALL
                SELECT 'PRICE', NULL, COALESCE(ticket_name, price_kind),
                       CASE WHEN free_of_charge THEN '무료' WHEN amount_krw IS NOT NULL THEN CONCAT(amount_krw, '원') END,
                       source_url, checked_at, %s
                FROM place_price WHERE place_id = ? AND price_basis = 'NORMAL' AND verification_status = 'VERIFIED'
                  AND (%s <= ? OR valid_until < ?)
                UNION ALL
                SELECT 'OPERATING', NULL, NULL, NULL, official_source_url, compared_at, NULL
                FROM place_operating_info legacy WHERE legacy.place_id = ? AND (
                    (verification_status = 'VERIFIED' AND %s <= ?)
                    OR (verification_status = 'NEEDS_REVIEW' AND EXISTS (
                        SELECT 1 FROM place_verification_audit a
                        WHERE a.entity_kind = 'OPERATING' AND a.entity_id = legacy.place_id
                          AND a.action = 'RECHECK_REQUIRED'))
                )
                """.formatted(VerificationReviewPolicy.FACT_REVIEW_DUE,
                VerificationRecheckStore.priceScope("place_price"), VerificationReviewPolicy.PRICE_REVIEW_DUE,
                VerificationReviewPolicy.OPERATING_REVIEW_DUE),
                (row, n) -> new VerificationRecheckStore.Previous(row.getString("kind"), row.getString("field_key"),
                        row.getString("label"), row.getString("previous_value"), row.getString("source_url"),
                        row.getObject("checked_at", LocalDateTime.class), row.getString("scope_key")),
                placeId, now, now.toLocalDate(), placeId, now, now.toLocalDate(), placeId, now);
        return java.util.stream.Stream.concat(rechecks.previousForPlace(placeId).stream(), expired.stream())
                .filter(row -> !"PRICE".equals(row.kind()) || row.scopeKey() == null || !validPriceScopes.contains(row.scopeKey()))
                .map(row -> {
                    boolean canShow = row.checkedAt() != null && row.value() != null && row.sourceUrl() != null
                            && PlaceBasicInfoService.isOfficialUrl(row.sourceUrl());
                    return new PlaceVerifiedDetailsResponse.RecheckHint(row.kind(), row.fieldKey(), row.label(),
                            canShow ? row.value() : null, canShow ? row.checkedAt() : null);
                }).distinct().toList();
    }

    private record ScopedPrice(String scopeKey, PlaceVerifiedDetailsResponse.Price price) {}
}
