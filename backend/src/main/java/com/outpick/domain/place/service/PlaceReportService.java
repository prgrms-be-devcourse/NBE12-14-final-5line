package com.outpick.domain.place.service;

import com.outpick.domain.member.entity.MemberRole;
import com.outpick.domain.member.service.MemberService;
import com.outpick.domain.notification.repository.AdminNotificationStore;
import com.outpick.domain.notification.service.AdminWorkChanged;
import com.outpick.domain.place.dto.PlaceReportResolutionRequest;
import com.outpick.domain.place.dto.PlaceReportResponse;
import com.outpick.domain.place.entity.PlacePublishStatus;
import com.outpick.domain.place.entity.PlaceReport;
import com.outpick.domain.place.exception.PlaceErrorCode;
import com.outpick.domain.place.repository.PlaceReportRepository;
import com.outpick.domain.place.repository.PlaceRepository;
import com.outpick.global.error.BusinessException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlaceReportService {
    private final MemberService members;
    private final com.outpick.domain.member.repository.MemberRepository memberRows;
    private final PlaceRepository places;
    private final PlaceReportRepository reports;
    private final AdminNotificationStore notifications;
    private final ApplicationEventPublisher events;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    private final PlaceBasicInfoService basicInfo;
    private final AdminEvidenceService adminEvidence;

    /** 장소 공개 상태를 확인하고 제보와 관리자 알림 이벤트를 함께 저장합니다. */
    @Transactional
    public PlaceReportResponse create(long memberId, long placeId, String reason, java.util.UUID requestId) {
        memberRows.lockById(memberId).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        String normalized = reason.strip();
        String key = requestId == null ? null : requestId.toString();
        if (key != null) {
            var previous = reports.findByReceipt(memberId, key);
            if (previous.isPresent()) {
                var report = previous.get();
                if (report.getPlace().getId() != placeId || !report.getReason().equals(normalized)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT);
                }
                return PlaceReportResponse.from(report);
            }
        }
        var place = places.findLockedById(placeId)
                .filter(candidate -> candidate.getPublishStatus() == PlacePublishStatus.PUBLISHED)
                .orElseThrow(() -> new BusinessException(PlaceErrorCode.PLACE_NOT_FOUND.getErrorCode()));
        var report = reports.findFirstByPlaceIdAndRequesterIdAndStatusAndReasonOrderByIdDesc(
                placeId, memberId, PlaceReport.Status.PENDING, normalized)
                .orElseGet(() -> {
                    var now = LocalDateTime.now();
                    if (reports.countByRequesterIdAndCreatedAtAfter(memberId, now.minusHours(1)) >= 20) {
                        throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
                    }
                    var saved = reports.save(new PlaceReport(place, memberId, normalized, now));
                    notifications.recordPlaceReport(saved.getId());
                    return saved;
                });
        if (key != null) {
            var now = LocalDateTime.now();
            var count = jdbc.queryForObject("SELECT COUNT(*) FROM place_report_receipt WHERE requester_id=? AND created_at>?",
                    Integer.class, memberId, now.minusHours(1));
            if (count >= 20) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
            jdbc.update("INSERT INTO place_report_receipt (requester_id,request_key,correction_request_id,created_at) VALUES (?,?,?,?)",
                    memberId, key, report.getId(), now);
        }
        return PlaceReportResponse.from(report);
    }

    public PlaceReportResponse.Page list(long memberId, int page, int size) {
        var result = reports.findByRequesterIdOrderByIdDesc(memberId, PageRequest.of(page, size))
                .map(PlaceReportResponse::from);
        return new PlaceReportResponse.Page(result.getContent(), page, size, result.getTotalElements());
    }

    public PlaceReportResponse detail(long memberId, long reportId) {
        return reports.findByIdAndRequesterId(reportId, memberId).map(PlaceReportResponse::from)
                .orElseThrow(() -> new BusinessException(PlaceErrorCode.PLACE_REPORT_NOT_FOUND.getErrorCode()));
    }

    public PlaceReportResponse.Page adminList(long memberId, PlaceReport.Status status, int page, int size) {
        requireAdmin(memberId);
        var pageable = PageRequest.of(page, size);
        var result = status == null ? reports.findAllByOrderByIdDesc(pageable) : reports.findByStatusOrderByIdDesc(status, pageable);
        return new PlaceReportResponse.Page(result.map(PlaceReportResponse::from).getContent(), page, size, result.getTotalElements());
    }

    public PlaceReportResponse.AdminDetail adminDetail(long memberId, long reportId) {
        requireAdmin(memberId);
        return reports.findById(reportId).map(PlaceReportResponse.AdminDetail::from)
                .orElseThrow(() -> new BusinessException(PlaceErrorCode.PLACE_REPORT_NOT_FOUND.getErrorCode()));
    }

    /** 제보를 잠가 중복 처리를 막고, 반영할 때 장소도 잠가 변경을 같은 트랜잭션에서 저장합니다. */
    @Transactional
    public PlaceReportResponse resolve(long memberId, long reportId, PlaceReportResolutionRequest request) {
        requireAdmin(memberId);
        var report = reports.findLockedById(reportId)
                .orElseThrow(() -> new BusinessException(PlaceErrorCode.PLACE_REPORT_NOT_FOUND.getErrorCode()));
        boolean approved = request.result() == PlaceReportResolutionRequest.Result.APPROVED;
        if (approved && report.getStatus() == PlaceReport.Status.PENDING) {
            applyCorrection(memberId, report.getPlace().getId(), request);
        }
        report.resolve(memberId, approved, request.reason());
        events.publishEvent(new AdminWorkChanged(AdminWorkChanged.Type.PLACE_REPORT));
        return PlaceReportResponse.from(report);
    }

    private void applyCorrection(long memberId, long placeId, PlaceReportResolutionRequest request) {
        if (request.priceChange() != null) {
            adminEvidence.applyPriceCorrection(memberId, placeId, request.priceChange());
        } else if (request.factChange() != null) {
            adminEvidence.applyFactCorrection(memberId, placeId, request.factChange());
        } else {
            var place = places.findLockedById(placeId)
                    .orElseThrow(() -> new BusinessException(PlaceErrorCode.PLACE_NOT_FOUND.getErrorCode()));
            var changes = request.changes();
            String description = changes.description();
            basicInfo.update(place, memberId, changes.name() == null ? place.getName() : changes.name(),
                    changes.address() == null ? place.getAddress() : changes.address(),
                    description == null ? place.getIntroduce() : description.isEmpty() ? null : description,
                    request.evidence());
        }
    }

    private void requireAdmin(long memberId) {
        if (members.findActiveMember(memberId).getRole() != MemberRole.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "운영자만 이용할 수 있습니다.");
        }
    }
}
