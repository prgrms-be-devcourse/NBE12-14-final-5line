package com.outpick.domain.place.repository;

import com.outpick.domain.place.dto.PlacePageResponse;
import com.outpick.domain.place.dto.PlaceSearchRequest;
import com.outpick.domain.place.dto.PlaceSummaryResponse;
import com.outpick.domain.place.entity.Place;
import com.outpick.domain.place.entity.PlaceActivity;
import com.outpick.domain.place.entity.PlaceActivitySeason;
import com.outpick.domain.place.entity.PlacePublishStatus;
import com.outpick.domain.place.service.PlaceFilterService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.AbstractQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.HashMap;
import java.util.Collection;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class PlaceSearchRepository {
    private final EntityManager entityManager;
    private final NamedParameterJdbcTemplate jdbc;
    private final Clock placeClock;
    private final PlaceFilterService filters;

    // Static exports must match the exact published ID. Detail API aliases remain available separately.
    private static final String INDEXABLE_IDS = """
            SELECT p.place_id FROM place p
            WHERE p.publish_status = 1 AND TRIM(p.name) <> '' AND TRIM(p.name) NOT LIKE '[데모]%'
              AND NOT EXISTS (SELECT 1 FROM place_duplicate_alias a WHERE a.duplicate_place_id = p.place_id)
              AND EXISTS (SELECT 1 FROM place_activity pa
                  JOIN activity_type t ON t.activity_type_id = pa.activity_type_id
                  JOIN activity_category c ON c.activity_category_id = t.activity_category_id
                  WHERE pa.place_id = p.place_id AND t.name IN (:types) AND c.name IN (:categories))
            """;

    public List<Long> indexablePlaceIds() {
        return jdbc.queryForList(INDEXABLE_IDS + " ORDER BY p.place_id", Map.of(
                "types", PlaceFilterService.PUBLIC_ACTIVITY_TYPES,
                "categories", PlaceFilterService.PUBLIC_CATEGORIES), Long.class);
    }

    public boolean isIndexable(long id) {
        return !jdbc.queryForList(INDEXABLE_IDS + " AND p.place_id = :id", Map.of(
                "id", id, "types", PlaceFilterService.PUBLIC_ACTIVITY_TYPES,
                "categories", PlaceFilterService.PUBLIC_CATEGORIES), Long.class).isEmpty();
    }

    public PlacePageResponse search(PlaceSearchRequest request) {
        var regionIds = filters.equivalentRegionIds(request.regionId());
        var types = jdbc.queryForList("""
                SELECT t.activity_type_id FROM activity_type t
                JOIN activity_category c ON c.activity_category_id=t.activity_category_id
                WHERE t.name IN (:types) AND c.name IN (:categories)
                """, Map.of("types", PlaceFilterService.PUBLIC_ACTIVITY_TYPES,
                        "categories", PlaceFilterService.PUBLIC_CATEGORIES), Long.class);
        if (!request.activityTypeIds().isEmpty()) types.retainAll(request.activityTypeIds());
        boolean includeTotal = !Boolean.FALSE.equals(request.includeTotal());
        if (types.isEmpty()) return new PlacePageResponse(List.of(), request.page(), request.size(),
                includeTotal ? 0L : null, false);
        int offset = Math.multiplyExact(request.page(), request.size());
        int fetch = request.size() + 1;
        // Every point within this spherical cap outranks every point outside it.
        // Only accept a complete page; sparse areas, null coordinates and deep pages use global order.
        boolean cap = "distance".equals(request.sort()) && offset < 200;
        var found = fetchPage(request, regionIds, types, cap, offset, fetch);
        if (cap && found.size() < fetch) found = fetchPage(request, regionIds, types, false, offset, fetch);
        boolean hasNext = found.size() == fetch;
        var pageItems = hasNext ? found.subList(0, request.size()) : found;
        var previews = pricePreviews(pageItems);
        var activities = activityTypes(pageItems, request.activityTypeIds());
        var items = pageItems.stream().map(item -> item.withDiscoveryDetails(
                previews.get(item.id()), activities.getOrDefault(item.id(), List.of()))).toList();

        Long total = null;
        if (includeTotal) {
            total = !hasNext && (offset == 0 || !items.isEmpty())
                    ? (long) offset + items.size() : count(request, regionIds, types);
        }
        return new PlacePageResponse(items, request.page(), request.size(), total, hasNext);
    }

    private List<PlaceSummaryResponse> fetchPage(PlaceSearchRequest request, List<Long> regionIds,
            List<Long> types, boolean cap, int offset, int fetch) {
        var cb = entityManager.getCriteriaBuilder();
        var query = cb.createQuery(PlaceSummaryResponse.class);
        var place = query.from(Place.class);
        var image = place.join("representativeImage", JoinType.LEFT);
        query.select(cb.construct(PlaceSummaryResponse.class,
                place.get("id"), place.get("name"), place.get("address"), place.get("latitude"), place.get("longitude"),
                image.get("url"), image.get("attribution"), image.get("sourceUrl"), image.get("licenseType")));
        var conditions = predicates(request, regionIds, types, cb, query, place);
        var nameOrder = "name-desc".equals(request.sort()) ? cb.desc(place.get("name")) : cb.asc(place.get("name"));
        if("distance".equals(request.sort())) {
            var lat=cb.function("radians",Double.class,place.get("latitude"));
            var lng=cb.function("radians",Double.class,place.get("longitude"));
            double userLat=Math.toRadians(request.latitude().doubleValue());
            double userLng=Math.toRadians(request.longitude().doubleValue());
            var cosine=cb.sum(cb.prod(cb.function("sin",Double.class,lat),Math.sin(userLat)),
                cb.prod(cb.prod(cb.function("cos",Double.class,lat),Math.cos(userLat)),
                    cb.function("cos",Double.class,cb.diff(lng,userLng))));
            if (cap) {
                double radius = 0.5;
                double origin = request.latitude().doubleValue();
                // Pad the index range for floating-point rounding at the cap boundary.
                conditions.add(cb.between(place.get("latitude"), java.math.BigDecimal.valueOf(origin-radius-0.000001),
                        java.math.BigDecimal.valueOf(origin+radius+0.000001)));
                conditions.add(cb.greaterThan(cosine, Math.cos(Math.toRadians(radius)) + 1e-12));
            }
            var missing=cb.<Integer>selectCase().when(cb.or(cb.isNull(place.get("latitude")),cb.isNull(place.get("longitude"))),1).otherwise(0);
            query.orderBy(cb.asc(missing),cb.desc(cosine),cb.asc(place.get("id")));
        } else query.orderBy(nameOrder, cb.asc(place.get("id")));
        query.where(conditions.toArray(Predicate[]::new));
        return entityManager.createQuery(query).setFirstResult(offset).setMaxResults(fetch).getResultList();
    }

    private long count(PlaceSearchRequest request, List<Long> regionIds, List<Long> types) {
        var cb = entityManager.getCriteriaBuilder();
        var countQuery = cb.createQuery(Long.class);
        var countedPlace = countQuery.from(Place.class);
        countQuery.select(cb.count(countedPlace));
        countQuery.where(predicates(request, regionIds, types, cb, countQuery, countedPlace).toArray(Predicate[]::new));
        return entityManager.createQuery(countQuery).getSingleResult();
    }


    private Map<Long, List<String>> activityTypes(List<PlaceSummaryResponse> items, Collection<Long> requestedTypes) {
        if (items.isEmpty()) return Map.of();
        var result = new HashMap<Long, List<String>>();
        var ids = items.stream().map(PlaceSummaryResponse::id).toList();
        jdbc.query("""
                SELECT pa.place_id, t.name
                FROM place_activity pa
                JOIN activity_type t ON t.activity_type_id = pa.activity_type_id
                JOIN activity_category c ON c.activity_category_id = t.activity_category_id
                WHERE pa.place_id IN (:ids) AND t.name IN (:types) AND c.name IN (:categories)
                ORDER BY CASE WHEN t.activity_type_id IN (:requested) THEN 0 ELSE 1 END, pa.place_activity_id
                """, Map.of("ids", ids, "types", PlaceFilterService.PUBLIC_ACTIVITY_TYPES,
                "categories", PlaceFilterService.PUBLIC_CATEGORIES,
                "requested", requestedTypes.isEmpty() ? List.of(-1L) : requestedTypes), row -> {
            result.computeIfAbsent(row.getLong("place_id"), ignored -> new ArrayList<>()).add(row.getString("name"));
        });
        return result;
    }

    /** Show only a verified, current, general admission price; never use rental or child-only prices as a minimum. */
    private Map<Long, String> pricePreviews(List<PlaceSummaryResponse> items) {
        if (items.isEmpty()) return Map.of();
        var ids = items.stream().map(PlaceSummaryResponse::id).toList();
        LocalDate today = LocalDate.now(placeClock);
        Map<Long, String> result = new HashMap<>();
        jdbc.query("""
                SELECT place_id, MIN(amount_krw) AS amount,
                       MAX(CASE WHEN free_of_charge=1 THEN 1 ELSE 0 END) AS free
                FROM place_price
                WHERE place_id IN (:ids) AND verification_status='VERIFIED' AND verified_at IS NOT NULL
                  AND NOT EXISTS (SELECT 1 FROM place_activity pa JOIN activity_type atp ON atp.activity_type_id=pa.activity_type_id
                    WHERE pa.place_id=place_price.place_id AND atp.name IN ('해수욕장','스노클링'))
                  AND COALESCE(review_due_at, DATE_ADD(COALESCE(checked_at, verified_at), INTERVAL 30 DAY)) > :now
                  AND price_basis='NORMAL' AND price_kind='ADMISSION'
                  AND age_band IS NULL AND day_type IS NULL AND season_label IS NULL
                  AND duration_minutes IS NULL AND use_count IS NULL AND passenger_count IS NULL
                  AND residency_condition IS NULL AND (mandatory_extra_cost IS NULL OR mandatory_extra_cost=0)
                  AND (valid_from IS NULL OR valid_from<=:today)
                  AND (valid_until IS NULL OR valid_until>=:today)
                GROUP BY place_id
                """, Map.of("ids", ids, "today", today, "now", java.time.LocalDateTime.now(placeClock)), rs -> {
                    long id = rs.getLong("place_id");
                    Integer amount = (Integer) rs.getObject("amount");
                    if (rs.getInt("free") == 1 && amount != null && amount == 0) result.put(id, "무료");
                    else if (amount != null && amount > 0) result.put(id, "기본 입장료 " + String.format("%,d", amount) + "원");
                });
        return result;
    }
    private List<Predicate> predicates(PlaceSearchRequest request, List<Long> regionIds, List<Long> types, CriteriaBuilder cb, AbstractQuery<?> query, Root<Place> place) {
        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.equal(place.get("publishStatus"), PlacePublishStatus.PUBLISHED));
        if (request.query() != null) {
            String text = "%" + escapeLike(request.query()) + "%";
            predicates.add(cb.or(cb.like(place.get("name"), text, '\\'), cb.like(place.get("nameAlias"), text, '\\')));
        }
        if (request.regionId() != null) {
            var region = place.join("region");
            var parent = region.join("parent", JoinType.LEFT);
            // 현재 지역 모델의 시·도 / 시·군·구 탐색을 지원한다.
            predicates.add(cb.or(region.get("id").in(regionIds), parent.get("id").in(regionIds)));
        }
        if (request.south() != null) {
            predicates.add(cb.between(place.get("latitude"), request.south(), request.north()));
            predicates.add(cb.between(place.get("longitude"), request.west(), request.east()));
        }
        {
            var activityQuery = query.subquery(Integer.class);
            var activity = activityQuery.from(PlaceActivity.class);
            List<Predicate> conditions = new ArrayList<>();
            conditions.add(cb.equal(activity.get("place"), place));
            conditions.add(activity.get("activityType").get("id").in(types));
            if (request.environmentType() != null) conditions.add(activity.get("environmentType").in(request.environmentType(), "BOTH", "MIXED"));
            if (request.season() != null) {
                var seasonQuery = activityQuery.subquery(Integer.class);
                var season = seasonQuery.from(PlaceActivitySeason.class);
                seasonQuery.select(cb.literal(1)).where(
                        cb.equal(season.get("placeActivity"), activity), cb.equal(season.get("season"), request.season()));
                conditions.add(cb.exists(seasonQuery));
            }
            activityQuery.select(cb.literal(1)).where(conditions.toArray(Predicate[]::new));
            // EXISTS로 장소 행을 늘리지 않아 페이지와 결과 수에 중복이 생기지 않는다.
            predicates.add(cb.exists(activityQuery));
        }
        return predicates;
    }

    private String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
