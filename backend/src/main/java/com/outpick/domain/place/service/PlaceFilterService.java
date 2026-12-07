package com.outpick.domain.place.service;

import com.outpick.domain.place.dto.AdminPlaceEditOptions;
import com.outpick.domain.place.dto.PlaceFilterResponse;
import com.outpick.domain.place.entity.ActivityCategory;
import com.outpick.domain.place.entity.ActivityType;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlaceFilterService {
    public static final java.util.Set<String> PUBLIC_CATEGORIES = java.util.Set.of(
            "아이스스케이팅", "해수욕장", "워터파크",
            "루지·레일바이크·중력 레이싱", "스키", "눈썰매");
    public static final java.util.Set<String> PUBLIC_ACTIVITY_TYPES = java.util.Set.of(
            "아이스스케이팅", "해수욕장", "워터파크",
            "루지", "레일바이크", "중력 레이싱", "스키", "눈썰매");
    private final EntityManager em;

    /** 장소 편집에 쓸 하위 지역과 개별 종목을 이름과 함께 조회합니다. */
    public AdminPlaceEditOptions getEditOptions() {
        var regions = em.createQuery("""
                select new com.outpick.domain.place.dto.AdminPlaceEditOptions$RegionOption(r.id, r.name, p.name)
                from Region r left join r.parent p where r.name is not null
                order by coalesce(p.name, r.name), case when p.id is null then 0 else 1 end, r.name, r.id
                """, AdminPlaceEditOptions.RegionOption.class).getResultList();
        var activities = em.createQuery("""
                select new com.outpick.domain.place.dto.AdminPlaceEditOptions$ActivityOption(a.id, a.name, c.name)
                from ActivityType a join a.category c where a.name is not null order by c.name, a.name, a.id
                """, AdminPlaceEditOptions.ActivityOption.class).getResultList();
        return new AdminPlaceEditOptions(regions, activities);
    }

    private List<PlaceFilterResponse.RegionOption> rootRegions() {
        return em.createQuery("""
                select new com.outpick.domain.place.dto.PlaceFilterResponse$RegionOption(r.id, r.name)
                from Region r where r.parent is null and r.name is not null order by r.id
                """, PlaceFilterResponse.RegionOption.class).getResultList();
    }

    public List<Long> equivalentRegionIds(Long id) {
        if (id == null) return List.of();
        var roots = rootRegions();
        String name = roots.stream().filter(region -> region.id().equals(id))
                .map(PlaceFilterResponse.RegionOption::name).map(PlaceFilterService::canonicalRegionName)
                .filter(java.util.Objects::nonNull).findFirst().orElse(null);
        if (name == null) return List.of(id);
        return roots.stream().filter(region -> name.equals(canonicalRegionName(region.name())))
                .map(PlaceFilterResponse.RegionOption::id).toList();
    }

    private static String canonicalRegionName(String name) {
        return switch (name.trim()) {
            case "서울", "서울특별시", "서울시" -> "서울";
            case "부산", "부산광역시", "부산시" -> "부산";
            case "대구", "대구광역시", "대구시" -> "대구";
            case "인천", "인천광역시", "인천시" -> "인천";
            case "광주", "광주광역시", "광주시" -> "광주";
            case "대전", "대전광역시", "대전시" -> "대전";
            case "울산", "울산광역시", "울산시" -> "울산";
            case "세종", "세종시", "세종특별자치시" -> "세종";
            case "경기", "경기도" -> "경기";
            case "강원", "강원도", "강원특별자치도" -> "강원";
            case "충북", "충청북도" -> "충북";
            case "충남", "충청남도" -> "충남";
            case "전북", "전라북도", "전북특별자치도" -> "전북";
            case "전남", "전라남도" -> "전남";
            case "전남광주통합특별시" -> "전남·광주";
            case "경북", "경상북도" -> "경북";
            case "경남", "경상남도" -> "경남";
            case "제주", "제주도", "제주특별자치도" -> "제주";
            default -> null;
        };
    }

    public PlaceFilterResponse getFilters() {
        var groupedRegions = new java.util.TreeMap<String, List<PlaceFilterResponse.RegionOption>>();
        for (var region : rootRegions()) {
            String name = canonicalRegionName(region.name());
            if (name != null) groupedRegions.computeIfAbsent(name, key -> new java.util.ArrayList<>()).add(region);
        }
        var regions = groupedRegions.entrySet().stream().map(entry -> new PlaceFilterResponse.RegionOption(
                entry.getValue().getFirst().id(), entry.getKey(),
                entry.getValue().stream().map(PlaceFilterResponse.RegionOption::name).distinct().toList())).toList();
        var types = em.createQuery("select a from ActivityType a join fetch a.category order by a.id", ActivityType.class)
                .getResultList().stream().filter(type -> PUBLIC_ACTIVITY_TYPES.contains(type.getName()))
                .collect(Collectors.groupingBy(
                        type -> type.getCategory().getId(), Collectors.mapping(ActivityType::getId, Collectors.toList())));
        java.util.Map<Long, Long> counts = new java.util.HashMap<>();
        @SuppressWarnings("unchecked")
        List<Object[]> countRows = em.createNativeQuery("""
                SELECT c.activity_category_id, COUNT(DISTINCT p.place_id)
                FROM activity_category c
                JOIN activity_type t ON t.activity_category_id=c.activity_category_id
                JOIN place_activity pa ON pa.activity_type_id=t.activity_type_id
                JOIN place p ON p.place_id=pa.place_id
                WHERE p.publish_status=1 AND t.name IN ('아이스스케이팅','해수욕장','워터파크','루지','레일바이크','중력 레이싱','스키','눈썰매')
                GROUP BY c.activity_category_id
                """).getResultList();
        for (Object[] row : countRows) counts.put(((Number)row[0]).longValue(), ((Number)row[1]).longValue());
        var categories = em.createQuery("select c from ActivityCategory c where c.name is not null order by c.id", ActivityCategory.class)
                .getResultList().stream().filter(category -> PUBLIC_CATEGORIES.contains(category.getName()))
                .map(category -> new PlaceFilterResponse.CategoryOption(
                        category.getId(), category.getName(), types.getOrDefault(category.getId(), List.of()),
                        counts.getOrDefault(category.getId(), 0L))).toList();
        return new PlaceFilterResponse(regions, categories);
    }
}
