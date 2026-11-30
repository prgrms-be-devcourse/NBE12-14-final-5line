package com.outpick.domain.place.service;

import com.outpick.domain.member.service.MemberService;
import com.outpick.domain.member.entity.MemberRole;
import com.outpick.global.error.BusinessException;
import com.outpick.global.error.ErrorCode;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlaceReportService {
    private final JdbcTemplate jdbc;
    private final MemberService members;
    public enum Category { PRICE, HOURS, LOCATION, CLOSED, FACILITIES, SAFETY, OTHER }
    public enum Status { PENDING, IN_REVIEW, RESOLVED, REJECTED }
    private static final String SELECT = """
        SELECT r.report_id AS id, r.place_id AS placeId, p.name AS placeName,
          r.category, r.description, r.source_url AS sourceUrl, r.status,
          r.response_memo AS responseMemo, r.created_at AS createdAt, r.processed_at AS processedAt
        FROM place_error_report r JOIN place p ON p.place_id=r.place_id
        """;
    private BusinessException error(HttpStatus status, String code, String message) {
        return new BusinessException(new ErrorCode(status, code, message));
    }
    private void admin(long id) {
        if (members.findActiveMember(id).getRole() != MemberRole.ADMIN)
            throw error(HttpStatus.FORBIDDEN, "ADMIN_REQUIRED", "운영자만 제보를 처리할 수 있습니다.");
    }
    @Transactional
    public void create(long placeId, long memberId, Category category, String description, String sourceUrl) {
        members.findActiveMember(memberId);
        jdbc.queryForObject("SELECT user_id FROM `user` WHERE user_id=? FOR UPDATE", Long.class, memberId);
        if (jdbc.queryForObject("SELECT COUNT(*) FROM place WHERE place_id=? AND publish_status=1", Long.class, placeId) == 0)
            throw error(HttpStatus.NOT_FOUND, "PLACE_NOT_FOUND", "장소를 찾을 수 없습니다.");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM place_error_report WHERE reporter_id=? AND place_id=? AND category=? AND status IN ('PENDING','IN_REVIEW')", Long.class, memberId, placeId, category.name()) > 0)
            throw error(HttpStatus.CONFLICT, "REPORT_ALREADY_PENDING", "같은 항목의 제보를 검토 중입니다. 내 제보 상태를 확인해 주세요.");
        if (jdbc.queryForObject("SELECT COUNT(*) FROM place_error_report WHERE reporter_id=? AND created_at>=CURRENT_TIMESTAMP - INTERVAL 1 DAY", Long.class, memberId) >= 10)
            throw error(HttpStatus.TOO_MANY_REQUESTS, "REPORT_LIMIT", "하루 최대 10건까지 제보할 수 있습니다.");
        String url = sourceUrl == null || sourceUrl.isBlank() ? null : sourceUrl.trim();
        if (url != null) {
            try {
                var uri = java.net.URI.create(url);
                if (!("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())) || uri.getHost()==null || uri.getUserInfo()!=null) throw new IllegalArgumentException();
            } catch (IllegalArgumentException e) {
                throw error(HttpStatus.BAD_REQUEST, "INVALID_SOURCE_URL", "올바른 http 또는 https 주소를 입력해 주세요.");
            }
        }
        jdbc.update("INSERT INTO place_error_report(place_id,reporter_id,category,description,source_url) VALUES(?,?,?,?,?)", placeId,memberId,category.name(),description.trim(),url);
    }
    public Map<String,Object> list(long memberId, boolean isAdmin, Status status, int page) {
        if (isAdmin) admin(memberId); else members.findActiveMember(memberId);
        String where = isAdmin ? " WHERE 1=1" : " WHERE r.reporter_id=?";
        var args = new java.util.ArrayList<Object>();
        if (!isAdmin) args.add(memberId);
        if (status != null) { where += " AND r.status=?"; args.add(status.name()); }
        long total = jdbc.queryForObject("SELECT COUNT(*) FROM place_error_report r"+where, Long.class,args.toArray());
        args.add(page*20); args.add(20);
        List<Map<String,Object>> items=jdbc.queryForList(SELECT+where+" ORDER BY r.created_at DESC,r.report_id DESC LIMIT ?,?",args.toArray());
        return Map.of("items",items,"total",total,"page",page,"size",20);
    }
    @Transactional
    public void process(long memberId, long id, Status status, String memo) {
        admin(memberId);
        if (status == Status.PENDING) throw error(HttpStatus.BAD_REQUEST,"INVALID_REPORT_STATUS","접수 상태로 되돌릴 수 없습니다.");
        if ((status==Status.RESOLVED || status==Status.REJECTED) && (memo==null || memo.isBlank()))
            throw error(HttpStatus.BAD_REQUEST,"RESPONSE_REQUIRED","처리 결과를 입력해 주세요.");
        int changed=jdbc.update("UPDATE place_error_report SET status=?,response_memo=?,processor_id=?,processed_at=CURRENT_TIMESTAMP(6) WHERE report_id=? AND status IN ('PENDING','IN_REVIEW') AND status<>?",
            status.name(),memo==null?null:memo.trim(),memberId,id,status.name());
        if(changed==0) throw error(HttpStatus.CONFLICT,"REPORT_ALREADY_PROCESSED","제보 상태가 변경되었습니다. 목록을 새로 확인해 주세요.");
    }
}
