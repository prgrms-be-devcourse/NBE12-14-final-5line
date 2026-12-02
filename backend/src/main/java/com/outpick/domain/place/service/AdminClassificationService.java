package com.outpick.domain.place.service;

import com.outpick.domain.member.entity.MemberRole;
import com.outpick.domain.member.service.MemberService;
import com.outpick.domain.place.dto.AdminClassificationRequest;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true)
public class AdminClassificationService {
    private final MemberService members;
    private final JdbcTemplate jdbc;
    public record RegionOption(long id, String name) {}
    public List<RegionOption> regions(long adminId) {
        requireAdmin(adminId);
        return jdbc.query("""
            SELECT r.region_id, CONCAT_WS(' ',p.name,r.name) FROM region r
            LEFT JOIN region p ON p.region_id=r.parent_region_id ORDER BY p.name,r.name,r.region_id
            """,(rs,n)->new RegionOption(rs.getLong(1),rs.getString(2)));
    }
    @Transactional
    public void update(long adminId,long placeId,AdminClassificationRequest request) {
        requireAdmin(adminId);
        if(jdbc.queryForList("SELECT place_id FROM place WHERE place_id=? FOR UPDATE",Long.class,placeId).isEmpty())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        if(jdbc.queryForObject("SELECT COUNT(*) FROM region WHERE region_id=?",Long.class,request.regionId())!=1)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"지역을 확인해 주세요.");
        var ids=new HashSet<>(jdbc.queryForList("SELECT place_activity_id FROM place_activity WHERE place_id=?",Long.class,placeId));
        var submitted=new HashSet<Long>();
        for(var activity:request.activities()) {
            if(!ids.contains(activity.placeActivityId())||!submitted.add(activity.placeActivityId())||
                (activity.environmentType()!=null&&!Set.of("INDOOR","OUTDOOR","BOTH").contains(activity.environmentType()))||
                !Set.of("SPRING","SUMMER","AUTUMN","WINTER").containsAll(activity.seasons())||
                new HashSet<>(activity.seasons()).size()!=activity.seasons().size())
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"장소 종목과 분류 값을 확인해 주세요.");
        }
        if(!submitted.equals(ids))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"모든 종목을 확인해 주세요.");
        jdbc.update("UPDATE place SET region_id=? WHERE place_id=?",request.regionId(),placeId);
        for(var activity:request.activities()) {
            jdbc.update("UPDATE place_activity SET environment_type=? WHERE place_id=? AND place_activity_id=?",
                activity.environmentType(),placeId,activity.placeActivityId());
            jdbc.update("DELETE FROM place_activity_season WHERE place_activity_id=?",activity.placeActivityId());
            for(String season:activity.seasons())jdbc.update("INSERT INTO place_activity_season(place_activity_id,season) VALUES (?,?)",activity.placeActivityId(),season);
        }
    }
    private void requireAdmin(long id) {
        if(members.findActiveMember(id).getRole()!=MemberRole.ADMIN)throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}
