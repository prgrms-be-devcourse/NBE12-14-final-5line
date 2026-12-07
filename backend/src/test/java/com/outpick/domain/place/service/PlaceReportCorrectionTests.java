package com.outpick.domain.place.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.outpick.domain.member.entity.Member;
import com.outpick.domain.member.repository.MemberRepository;
import com.outpick.domain.member.service.MemberService;
import com.outpick.domain.notification.repository.AdminNotificationStore;
import com.outpick.domain.place.dto.AdminFactDraftRequest;
import com.outpick.domain.place.dto.AdminPriceUpdateRequest;
import com.outpick.domain.place.dto.PlaceReportResolutionRequest;
import com.outpick.domain.place.entity.Place;
import com.outpick.domain.place.entity.PlaceReport;
import com.outpick.domain.place.repository.PlaceReportRepository;
import com.outpick.domain.place.repository.PlaceRepository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

class PlaceReportCorrectionTests {
    private static final long ADMIN_ID = 5;
    private static final long PLACE_ID = 10;
    private static final long REPORT_ID = 20;
    private final AdminEvidenceService evidence = mock(AdminEvidenceService.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final MemberService members = mock(MemberService.class);
    private final PlaceReportRepository reports = mock(PlaceReportRepository.class);
    private final PlaceReportService service = new PlaceReportService(members, mock(MemberRepository.class),
            mock(PlaceRepository.class), reports, mock(AdminNotificationStore.class),
            events, mock(JdbcTemplate.class), mock(PlaceBasicInfoService.class), evidence);
    private final LocalDateTime checkedAt = LocalDateTime.parse("2026-11-24T09:00:00");
    private PlaceReport report;

    @BeforeEach
    void setUp() {
        var place = mock(Place.class);
        when(place.getId()).thenReturn(PLACE_ID);
        report = new PlaceReport(place, 6L, "정보 오류", checkedAt);
        when(reports.findLockedById(REPORT_ID)).thenReturn(Optional.of(report));
        when(members.findActiveMember(ADMIN_ID)).thenReturn(Member.createAdmin("admin@example.org", "운영자", "password"));
    }

    @Test
    void approvesOnlyAfterExistingFactIsUpdatedAndVerified() {
        var change = new PlaceReportResolutionRequest.FactChange(30, "revision",
                new AdminFactDraftRequest("operatingHours", "\"10:00~18:00\"", "OFFICIAL_WEBSITE",
                        "https://example.org/hours", checkedAt, null, null));
        doAnswer(call -> {
            assertThat(report.getStatus()).isEqualTo(PlaceReport.Status.PENDING);
            return null;
        }).when(evidence).applyFactCorrection(ADMIN_ID, PLACE_ID, change);

        var response = service.resolve(ADMIN_ID, REPORT_ID, new PlaceReportResolutionRequest(
                PlaceReportResolutionRequest.Result.APPROVED, "공식 안내 확인", null, null, null, change));
        assertThat(response.status()).isEqualTo(PlaceReport.Status.APPROVED);
        verify(evidence).applyFactCorrection(ADMIN_ID, PLACE_ID, change);
        verify(events).publishEvent(any(Object.class));
    }

    @Test
    void leavesReportPendingWhenPriceVerificationFails() {
        var change = new PlaceReportResolutionRequest.PriceChange(31, "revision",
                new AdminPriceUpdateRequest(null, 15000, false, "OFFICIAL_WEBSITE",
                        "https://example.org/rates", checkedAt, null, null));
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST)).when(evidence)
                .applyPriceCorrection(ADMIN_ID, PLACE_ID, change);

        assertThatThrownBy(() -> service.resolve(ADMIN_ID, REPORT_ID, new PlaceReportResolutionRequest(
                PlaceReportResolutionRequest.Result.APPROVED, "공식 요금 확인", null, null, change, null)))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(report.getStatus()).isEqualTo(PlaceReport.Status.PENDING);
        assertThat(report.getResolutionReason()).isNull();
        verifyNoInteractions(events);
    }
}
