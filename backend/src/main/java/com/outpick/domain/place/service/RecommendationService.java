package com.outpick.domain.place.service;

import com.outpick.domain.member.service.MemberService;
import com.outpick.global.error.BusinessException;
import com.outpick.global.error.ErrorCode;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly=true)
public class RecommendationService {
    private final NamedParameterJdbcTemplate jdbc;
    private final MemberService members;
    private final Clock clock;
    private final double distanceWeight, operationWeight, popularityWeight;
    public RecommendationService(NamedParameterJdbcTemplate jdbc,MemberService members,Clock placeClock,
            @Value("${app.recommendation.distance-weight:0.4}") double distanceWeight,
            @Value("${app.recommendation.operation-weight:0.2}") double operationWeight,
            @Value("${app.recommendation.popularity-weight:0.1}") double popularityWeight) {
        if(distanceWeight<=0||operationWeight<=0||popularityWeight<=0 || !Double.isFinite(distanceWeight+operationWeight+popularityWeight)) throw new IllegalArgumentException("추천 가중치는 양수여야 합니다.");
        this.jdbc=jdbc;this.members=members;this.clock=placeClock;
        this.distanceWeight=distanceWeight;this.operationWeight=operationWeight;this.popularityWeight=popularityWeight;
    }
    // Cache only ranked public IDs and the population-wide normalization denominator.
    // Re-read publication, category, card data and scoring inputs on every hit.
    private record Audience(Long category, String season) {}
    private record Ranking(List<Long> ids, long peakPopularity, long createdNanos) {}
    private final Map<Audience, Ranking> guestRankings = Collections.synchronizedMap(
            new LinkedHashMap<>(16, 0.75f, true) {
                @Override protected boolean removeEldestEntry(Map.Entry<Audience, Ranking> eldest) {
                    return size() > 32;
                }
            });
    private static final long RANKING_TTL = java.time.Duration.ofSeconds(60).toNanos();
    private static final int MAX_RESULTS = 30;

    public record Category(long id,String name) {}
    public record Interests(List<Category> availableCategories,List<Long> categoryIds) {}
    public Interests interests(long id) {
        members.findActiveMember(id);
        var available=jdbc.query("SELECT activity_category_id,name FROM activity_category WHERE name IN (:names) ORDER BY activity_category_id",Map.of("names",PlaceFilterService.PUBLIC_CATEGORIES),(rs,n)->new Category(rs.getLong(1),rs.getString(2)));
        var selected=jdbc.queryForList("SELECT activity_category_id FROM member_interest WHERE user_id=:id ORDER BY activity_category_id",Map.of("id",id),Long.class);
        return new Interests(available,selected.stream().filter(value->available.stream().anyMatch(category->category.id()==value)).toList());
    }
    @Transactional
    public Interests save(long id,List<Long> ids) {
        var allowed=interests(id).availableCategories().stream().map(Category::id).toList();
        if(ids.size()>6 || new HashSet<>(ids).size()!=ids.size() || ids.stream().anyMatch(value->value==null||!allowed.contains(value)))
            throw new BusinessException(new ErrorCode(HttpStatus.BAD_REQUEST,"INVALID_INTERESTS","공개 카테고리에서 중복 없이 선택해 주세요."));
        jdbc.queryForObject("SELECT user_id FROM `user` WHERE user_id=:id FOR UPDATE",Map.of("id",id),Long.class);
        jdbc.update("DELETE FROM member_interest WHERE user_id=:id",Map.of("id",id));
        for(long category:ids) jdbc.update("INSERT INTO member_interest(user_id,activity_category_id) VALUES(:id,:category)",Map.of("id",id,"category",category));
        return interests(id);
    }
    /** Missing components have no weight, including the not-yet-collected review star rating. */
    public static double normalizedScore(Double distance,Double rating,Double operation,Double popularity,double dw,double rw,double ow,double pw) {
        Double[] values={distance,rating,operation,popularity};double[] weights={dw,rw,ow,pw};double sum=0,total=0;
        for(int i=0;i<values.length;i++)if(values[i]!=null){sum+=Math.clamp(values[i],0,1)*weights[i];total+=weights[i];}
        return total==0?0:sum/total;
    }
    public Map<String,Object> recommend(Long memberId,Double lat,Double lng,int limit,Long filter) {
        if((lat==null)!=(lng==null)) throw new BusinessException(new ErrorCode(HttpStatus.BAD_REQUEST,"INVALID_COORDINATES","위도와 경도를 함께 입력해 주세요."));
        var preferences=memberId==null?List.<Long>of():interests(memberId).categoryIds();
        var options=filter==null ? List.<Long>of() : jdbc.queryForList("SELECT activity_category_id FROM activity_category WHERE name IN (:names)",Map.of("names",PlaceFilterService.PUBLIC_CATEGORIES),Long.class);
        if(filter!=null&&!options.contains(filter))throw new BusinessException(new ErrorCode(HttpStatus.BAD_REQUEST,"INVALID_CATEGORY","공개 카테고리를 선택해 주세요."));
        Map<String,Object> params=new HashMap<>();params.put("ids",preferences.isEmpty()?List.of(-1L):preferences);params.put("publicNames",PlaceFilterService.PUBLIC_ACTIVITY_TYPES);
        params.put("filter",filter);params.put("lat",lat);params.put("lng",lng);params.put("limit",limit);params.put("dw",distanceWeight);params.put("ow",operationWeight);params.put("pw",popularityWeight);
        int month=LocalDate.now(clock).getMonthValue();params.put("season",month>=3&&month<=5?"SPRING":month>=6&&month<=8?"SUMMER":month>=9&&month<=11?"AUTUMN":"WINTER");
        boolean shared = memberId == null && lat == null;
        var audience = new Audience(filter, (String) params.get("season"));
        var cached = shared ? guestRankings.get(audience) : null;
        List<Map<String, Object>> items = List.of();
        boolean hit = cached != null && System.nanoTime() - cached.createdNanos() < RANKING_TTL;
        if (hit) {
            params.put("candidates", cached.ids());
            params.put("peak", cached.peakPopularity());
            params.put("limit", MAX_RESULTS);
            items = rank(params, preferences, true);
            // If a place disappeared or became ineligible, refill from the full population.
            hit = items.size() == cached.ids().size() && items.stream()
                    .noneMatch(item -> (Long) item.get("_popularity") > cached.peakPopularity());
        }
        if (!hit) {
            params.put("limit", shared ? MAX_RESULTS : limit);
            items = rank(params, preferences, false);
            if (shared && !items.isEmpty()) {
                var ids = items.stream().map(item -> (Long) item.get("id")).toList();
                guestRankings.put(audience, new Ranking(ids, (Long) items.getFirst().get("_peak"), System.nanoTime()));
            }
        }
        items = items.subList(0, Math.min(items.size(), limit));
        items.forEach(item -> {
            item.remove("_peak");
            item.remove("_popularity");
        });
        return Map.of("items",items,"hasInterests",!preferences.isEmpty(),"personalized",memberId!=null&&!preferences.isEmpty(),"ratingAvailable",false);
    }

    private List<Map<String,Object>> rank(Map<String,Object> params, List<Long> preferences, boolean limited) {
        // Aggregation and ranking stay in MySQL; at most `limit` card rows leave the database.
        String sql="""
            WITH favorites AS (SELECT place_id,COUNT(*) n FROM favorite %s GROUP BY place_id),
            reviews AS (SELECT place_id,COUNT(*) n FROM review WHERE publish_status=1 %s GROUP BY place_id),
            candidates AS (
              SELECT p.place_id,p.name,p.address,p.latitude,p.longitude,p.operation_status,
                COALESCE(MIN(CASE WHEN c.activity_category_id IN (:ids) THEN c.activity_category_id END),MIN(c.activity_category_id)) category_id,
                MAX(c.activity_category_id IN (:ids)) matched,
                COALESCE(f.n,0) favorite_count,COALESCE(rv.n,0) review_count,
                CASE WHEN p.operation_status IN ('CLOSED','SUSPENDED','PERMANENTLY_CLOSED','TEMPORARILY_CLOSED') THEN 0
                     WHEN COUNT(s.activity_season_id)>0 THEN IF(MAX(s.season=:season OR s.season='ALL_YEAR'),1,0.25) ELSE NULL END operation_score,
                CASE WHEN :lat IS NOT NULL AND p.latitude BETWEEN -90 AND 90 AND p.longitude BETWEEN -180 AND 180
                  THEN 6371*2*ASIN(SQRT(LEAST(1,POW(SIN(RADIANS(p.latitude-:lat)/2),2)+COS(RADIANS(:lat))*COS(RADIANS(p.latitude))*POW(SIN(RADIANS(p.longitude-:lng)/2),2)))) ELSE NULL END distance_km
              FROM place p JOIN place_activity pa ON pa.place_id=p.place_id
              JOIN activity_type t ON t.activity_type_id=pa.activity_type_id
              JOIN activity_category c ON c.activity_category_id=t.activity_category_id
              LEFT JOIN place_activity_season s ON s.place_activity_id=pa.place_activity_id
              LEFT JOIN favorites f ON f.place_id=p.place_id LEFT JOIN reviews rv ON rv.place_id=p.place_id
              WHERE p.publish_status=1 %s AND t.name IN (:publicNames) AND (:filter IS NULL OR c.activity_category_id=:filter)
              GROUP BY p.place_id,p.name,p.address,p.latitude,p.longitude,p.operation_status,f.n,rv.n
            ), population AS (
              SELECT candidates.*, %s peak_popularity FROM candidates
            ), factors AS (
              SELECT *,IF(distance_km IS NULL,NULL,1/(1+distance_km/50)) distance_score,
              CASE WHEN peak_popularity>0 THEN LN(1+favorite_count+review_count)/LN(1+peak_popularity) ELSE NULL END popularity_score
              FROM population
            ), scored AS (
              SELECT *, (COALESCE(distance_score*:dw,0)+COALESCE(operation_score*:ow,0)+COALESCE(popularity_score*:pw,0)) /
              NULLIF(IF(distance_score IS NULL,0,:dw)+IF(operation_score IS NULL,0,:ow)+IF(popularity_score IS NULL,0,:pw),0) score FROM factors
            ), ranked AS (
              SELECT *,ROW_NUMBER() OVER(PARTITION BY matched,category_id ORDER BY COALESCE(score,0) DESC,IF(operation_score=0,1,0),place_id) category_rank FROM scored
            )
            SELECT r.*,c.name category_name,i.url,i.attribution,i.source_url,i.license_type
            FROM ranked r JOIN activity_category c ON c.activity_category_id=r.category_id
            LEFT JOIN place_representative_image i ON i.place_id=r.place_id
            ORDER BY matched DESC,category_rank,COALESCE(score,0) DESC,IF(operation_score=0,1,0),place_id LIMIT :limit
            """.formatted(limited ? "WHERE place_id IN (:candidates)" : "",
                    limited ? "AND place_id IN (:candidates)" : "",
                    limited ? "AND p.place_id IN (:candidates)" : "",
                    limited ? ":peak" : "MAX(favorite_count+review_count) OVER()");
        return jdbc.query(sql,params,(rs,row)->{
            Map<String,Object> place=new LinkedHashMap<>();place.put("id",rs.getLong("place_id"));place.put("name",rs.getString("name"));place.put("address",rs.getString("address"));place.put("latitude",rs.getObject("latitude"));place.put("longitude",rs.getObject("longitude"));
            place.put("representativeImage",rs.getString("url"));place.put("imageAttribution",rs.getString("attribution"));place.put("imageSourceUrl",rs.getString("source_url"));place.put("imageLicense",rs.getString("license_type"));
            boolean matched=rs.getBoolean("matched");var reasons=new ArrayList<String>();if(matched)reasons.add("관심 종목과 일치하는 장소");
            Number distance=(Number)rs.getObject("distance_km");if(distance!=null&&distance.doubleValue()<=30)reasons.add("현재 위치에서 가까운 장소");
            Number operation=(Number)rs.getObject("operation_score");if(operation!=null&&operation.doubleValue()==1)reasons.add("현재 계절에 해당하는 활동");
            if(rs.getLong("favorite_count")>0)reasons.add("이용자가 즐겨찾기한 장소");else if(rs.getLong("review_count")>0)reasons.add("방문 후기가 있는 장소");
            if(reasons.isEmpty())reasons.add("공개 장소 둘러보기");
            place.put("categoryId",rs.getLong("category_id"));place.put("category",rs.getString("category_name"));place.put("recommendationType",matched?"PERSONALIZED":preferences.isEmpty()?"POPULAR":"POPULAR_FALLBACK");place.put("reasons",reasons);place.put("score",rs.getDouble("score"));place.put("distanceKm",distance);
            place.put("_popularity", rs.getLong("review_count") + rs.getLong("favorite_count"));
            place.put("_peak", rs.getLong("peak_popularity"));
            return place;
        });
    }
}
