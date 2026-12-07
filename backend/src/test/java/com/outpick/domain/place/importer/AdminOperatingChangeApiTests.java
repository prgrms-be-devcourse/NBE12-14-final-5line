package com.outpick.domain.place.importer;

import com.outpick.domain.member.AuthTestClient;
import com.outpick.domain.member.entity.Member;
import com.outpick.domain.member.repository.MemberRepository;
import com.outpick.domain.notification.repository.AdminNotificationStore;
import com.outpick.domain.notification.service.AdminNotificationProcessor;
import com.outpick.domain.place.entity.PlacePublishStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "OUTPICK_TOUR_OPERATING_ENABLED=true",
        "OUTPICK_TOUR_OPERATING_CRON=0 0 0 1 1 *",
        "TOUR_API_KEY=test-key"
})
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class AdminOperatingChangeApiTests {
    private static final String PASSWORD = "password123";
    private static final String PATH = "/api/v1/admin/place-operating-changes";
    private static final String NOTIFICATIONS = "/api/v1/admin/notifications";

    @Container @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4.13");

    @Autowired MockMvc mvc;
    @Autowired MemberRepository members;
    @Autowired PasswordEncoder passwords;
    @Autowired TourImportWriter placeWriter;
    @Autowired TourOperatingInfoWriter operatingWriter;
    @Autowired TourOperatingChangeReader changeReader;
    @Autowired TourOperatingCandidateStore candidateStore;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;
    @Autowired AdminNotificationStore notifications;
    @Autowired AdminNotificationProcessor notificationProcessor;
    @Autowired java.time.Clock placeClock;
    @Autowired com.outpick.domain.place.service.VerificationReviewPolicy verification;

    @Test
    @DisplayName("비로그인 사용자와 일반 회원은 운영 정보 검수 후보를 조회할 수 없다")
    void rejectsGuestAndNonAdminMember() throws Exception {
        mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
        var member = members.saveAndFlush(new Member("operation-review-user@example.com", "일반 회원", passwords.encode(PASSWORD)));
        mvc.perform(get(PATH).cookie(login(member).cookies())).andExpect(status().isForbidden());
        mvc.perform(get(NOTIFICATIONS)).andExpect(status().isUnauthorized());
        mvc.perform(get(NOTIFICATIONS).cookie(login(member).cookies())).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("페이지 크기가 1이어도 같은 공개 장소의 미처리 후보를 한 묶음에 모두 반환한다")
    void returnsPendingPublicCandidatesWithValuesAndSources() throws Exception {
        var admin = members.saveAndFlush(Member.createAdmin("operation-review-admin@example.com", "운영자", passwords.encode(PASSWORD)));
        long first = place("401", PlacePublishStatus.PUBLISHED);
        long second = place("402", PlacePublishStatus.PUBLISHED);
        long hidden = place("403", PlacePublishStatus.HIDDEN);
        addCandidate(first, "10:00", false);
        addCandidate(second, "feeInfo", null, "65,000원", false);
        addCandidate(second, "11:00", false);
        addCandidate(second, "12:00", true);
        addCandidate(hidden, "13:00", false);
        var adminCookies = login(admin).cookies();

        mvc.perform(get(PATH).param("size", "1").cookie(adminCookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].placeId").value(second))
                .andExpect(jsonPath("$.items[0].placeName").value("테스트 시설"))
                .andExpect(jsonPath("$.items[0].candidates.length()").value(2))
                .andExpect(jsonPath("$.items[0].candidates[0].candidateId").isNumber())
                .andExpect(jsonPath("$.items[0].candidates[0].field").value("operatingHours"))
                .andExpect(jsonPath("$.items[0].candidates[0].previousValue").value("09:00"))
                .andExpect(jsonPath("$.items[0].candidates[0].newValue").value("11:00"))
                .andExpect(jsonPath("$.items[0].candidates[0].previousSourceUrl").value("https://example.com/previous"))
                .andExpect(jsonPath("$.items[0].candidates[0].newSourceUrl").value("https://www.data.go.kr/data/15101578/openapi.do"))
                .andExpect(jsonPath("$.items[0].candidates[0].detectedAt").exists())
                .andExpect(jsonPath("$.items[0].candidates[1].field").value("feeInfo"));
        mvc.perform(get(PATH).param("page", "1").param("size", "1").cookie(adminCookies))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].placeId").value(first));
        mvc.perform(get(PATH).param("size", "51").cookie(adminCookies)).andExpect(status().isBadRequest());
        mvc.perform(get(PATH).param("placeId", Long.toString(second)).cookie(adminCookies))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].candidates.length()").value(2));
        mvc.perform(get(NOTIFICATIONS + "/work-counts").cookie(adminCookies))
                .andExpect(status().isOk()).andExpect(jsonPath("$.operatingReviewPlaces").value(2));
    }

    @Test
    @DisplayName("관리자 알림 목록은 수신자별로 이어서 조회하고 읽음도 해당 수신자에게만 적용한다")
    void listsAndMarksOnlyRecipientsOwnNotifications() throws Exception {
        var first = members.saveAndFlush(Member.createAdmin("inbox-first@example.com", "운영자 A", passwords.encode(PASSWORD)));
        var second = members.saveAndFlush(Member.createAdmin("inbox-second@example.com", "운영자 B", passwords.encode(PASSWORD)));
        long olderPlace = place("404", PlacePublishStatus.PUBLISHED);
        long newerPlace = place("405", PlacePublishStatus.PUBLISHED);
        for (long placeId : List.of(olderPlace, newerPlace)) {
            notifications.recordOperatingReview(placeId);
            notificationProcessor.process(jdbc.queryForObject("""
                    SELECT event_id FROM admin_notification_event WHERE event_type = 'OPERATING_REVIEW' AND target_id = ?
                    """, Long.class, placeId));
        }
        long firstNotification = jdbc.queryForObject("SELECT MAX(notification_id) FROM admin_notification WHERE recipient_user_id = ?",
                Long.class, first.getId());
        long secondNotification = jdbc.queryForObject("SELECT MAX(notification_id) FROM admin_notification WHERE recipient_user_id = ?",
                Long.class, second.getId());
        var firstSession = login(first);
        var secondSession = login(second);

        mvc.perform(get(NOTIFICATIONS).param("size", "1").cookie(firstSession.cookies()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].notificationId").value(firstNotification))
                .andExpect(jsonPath("$.items[0].targetId").value(newerPlace))
                .andExpect(jsonPath("$.nextBeforeId").value(firstNotification));
        mvc.perform(get(NOTIFICATIONS).param("beforeId", Long.toString(firstNotification)).cookie(firstSession.cookies()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].targetId").value(olderPlace));
        mvc.perform(firstSession.csrf(patch(NOTIFICATIONS + "/{id}/read", secondNotification)))
                .andExpect(status().isNotFound());
        mvc.perform(firstSession.csrf(patch(NOTIFICATIONS + "/{id}/read", firstNotification)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.readAt").isString());
        mvc.perform(get(NOTIFICATIONS).param("unreadOnly", "true").cookie(firstSession.cookies()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].targetId").value(olderPlace));
        mvc.perform(get(NOTIFICATIONS).param("unreadOnly", "true").cookie(secondSession.cookies()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].notificationId").value(secondNotification));

        mvc.perform(firstSession.csrf(patch(NOTIFICATIONS + "/read-all")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.updatedCount").value(1));
        mvc.perform(firstSession.csrf(patch(NOTIFICATIONS + "/read-all")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.updatedCount").value(0));
        mvc.perform(get(NOTIFICATIONS + "/unread-status").cookie(firstSession.cookies()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.hasUnread").value(false));
        mvc.perform(get(NOTIFICATIONS + "/unread-status").cookie(secondSession.cookies()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.hasUnread").value(true));
    }

    @Test
    @DisplayName("운영자가 승인하면 장소 상세에 새 값이 보이고 같은 후보의 재처리는 거절한다")
    void appliesApprovedValueOnceAndRecordsReviewer() throws Exception {
        var admin = members.saveAndFlush(Member.createAdmin("approve@example.com", "운영자", passwords.encode(PASSWORD)));
        long placeId = place("410", PlacePublishStatus.PUBLISHED);
        addCandidate(placeId, "10:00", false);
        long candidateId = candidateId(placeId);
        var adminSession = login(admin);
        String checkedAt = java.time.LocalDateTime.now(placeClock).minusDays(1).withNano(0)
                .format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        String body = """
                {"decision":"APPROVED","reason":"공식 홈페이지 확인","officialSourceUrl":"https://example.com/official","checkedAt":"%s","officialEvidenceConfirmed":true}
                """.formatted(checkedAt);
        mvc.perform(patch(PATH + "/{id}/resolution", candidateId).cookie(adminSession.cookies())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        resolve(adminSession, candidateId, body).andExpect(status().isNoContent());
        em.clear();
        mvc.perform(get("/api/v1/places/{id}", placeId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.operatingInfo.operatingHours").value("10:00"))
                .andExpect(jsonPath("$.operatingInfo.verificationStatus").value("NEEDS_REVIEW"))
                .andExpect(jsonPath("$.operatingInfo.comparedAt").value(checkedAt))
                .andExpect(jsonPath("$.verifiedDetails.facts.length()").value(1))
                .andExpect(jsonPath("$.verifiedDetails.facts[0].fieldKey").value("operatingHours"))
                .andExpect(jsonPath("$.verifiedDetails.facts[0].value").value("10:00"))
                .andExpect(jsonPath("$.verifiedDetails.facts[0].sourceUrl").value("https://example.com/official"))
                .andExpect(jsonPath("$.verifiedDetails.facts[0].checkedAt").value(checkedAt))
                .andExpect(jsonPath("$.verifiedDetails.facts[0].verifiedAt").isString())
                .andExpect(jsonPath("$.verifiedDetails.operating.restDays").doesNotExist());
        mvc.perform(get(PATH).cookie(adminSession.cookies())).andExpect(jsonPath("$.totalElements").value(0));
        assertThat(jdbc.queryForMap("""
                SELECT decision, resolved_by, resolution_reason FROM place_operating_change_candidate WHERE candidate_id = ?
                """, candidateId)).containsEntry("decision", "APPROVED")
                .containsEntry("resolved_by", admin.getId()).containsEntry("resolution_reason", "공식 홈페이지 확인");
        resolve(adminSession, candidateId, body).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("승인한 요금은 기존 요금 필드에 반영한다")
    void publishesApprovedFeeThroughTheSharedFeeField() throws Exception {
        var admin = members.saveAndFlush(Member.createAdmin("approve-fee@example.com", "운영자", passwords.encode(PASSWORD)));
        long placeId = place("412", PlacePublishStatus.PUBLISHED);
        jdbc.update("UPDATE place_operating_info SET fee_info = '60,000원' WHERE place_id = ?", placeId);
        addCandidate(placeId, "feeInfo", "60,000원", "65,000원", false);

        resolve(login(admin), candidateId(placeId), """
                {"decision":"APPROVED","officialSourceUrl":"https://example.com/official","checkedAt":"%s","officialEvidenceConfirmed":true}
                """.formatted(java.time.LocalDateTime.now().withNano(0))).andExpect(status().isNoContent());
        em.clear();
        mvc.perform(get("/api/v1/places/{id}", placeId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.operatingInfo.feeInfo").value("65,000원"));
    }

    @Test
    @DisplayName("TourAPI 수집부터 관리자 알림, 승인·반려, 공개 요금 재검수까지 이어진다")
    void detectsApprovesAndExpiresChangedFeeAndConditions() throws Exception {
        var admin = members.saveAndFlush(Member.createAdmin("fee-workflow@example.com", "운영자", passwords.encode(PASSWORD)));
        long placeId = place("413", PlacePublishStatus.PUBLISHED);
        long unchangedId = place("414", PlacePublishStatus.PUBLISHED);
        long emptyId = place("415", PlacePublishStatus.PUBLISHED);
        var now = java.time.LocalDateTime.now(placeClock).withNano(0);
        String facilityName = "요금 검수 시설";
        jdbc.update("UPDATE place SET name=? WHERE place_id=?", facilityName, placeId);
        jdbc.update("UPDATE place_operating_info SET fee_info='60,000원', rest_days='매주 월요일' WHERE place_id=?", placeId);
        jdbc.update("""
                INSERT INTO place_price(place_id,price_kind,price_basis,amount_krw,source_kind,source_url,checked_at,
                    verified_at,verification_status,review_due_at)
                VALUES (?,'ADMISSION','NORMAL',60000,'OFFICIAL_WEBSITE','https://example.com/old',?,?,'VERIFIED',?)
                """, placeId, now, now, now.plusDays(30));
        var client = new TourApiOperatingClient(id -> {
            String fields = switch (id) {
                case "413" -> """
                        ,"usefeeleports":"65,000원","reservation":"온라인 예약","expagerange":"만 7세 이상",
                        "usetimeleports":"10:00","restdateleports":"매주 화요일"
                        """;
                case "414" -> """
                        ,"usetimeleports":"09:00"
                        """;
                case "415" -> "";
                default -> throw new AssertionError("예상하지 않은 수집 ID: " + id);
            };
            return """
                {"response":{"header":{"resultCode":"0000"},"body":{"items":{"item":{
                  "contentid":"%s","contenttypeid":"28"%s}}}}}
                """.formatted(id, fields);
        });
        var baseline = changeReader.findPublishedAfter(placeId - 1, 3);
        var changes = new TourOperatingChangeReport().compare(baseline, client, placeId - 1);
        assertThat(changes.requested()).isEqualTo(3);
        assertThat(changes.unchanged()).isEqualTo(1);
        assertThat(changes.noData()).isEqualTo(1);
        assertThat(changes.candidates()).extracting(TourOperatingChangeReport.Candidate::placeId).containsExactly(placeId);
        assertThat(candidateStore.saveScheduled(changes.candidates()).saved()).isEqualTo(5);
        assertThat(candidateStore.saveScheduled(changes.candidates()).duplicate()).isEqualTo(5);
        var eventIds = jdbc.queryForList("""
                SELECT event_id FROM admin_notification_event
                WHERE event_type='OPERATING_REVIEW' AND target_id IN (?, ?, ?)
                """, Long.class, placeId, unchangedId, emptyId);
        assertThat(eventIds).hasSize(1);
        notificationProcessor.process(eventIds.getFirst());
        notificationProcessor.process(eventIds.getFirst());
        var session = login(admin);
        mvc.perform(get(NOTIFICATIONS).cookie(session.cookies()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].eventType").value("OPERATING_REVIEW"))
                .andExpect(jsonPath("$.items[0].targetId").value(placeId));
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM admin_notification WHERE event_id=? AND recipient_user_id=?
                """, Long.class, eventIds.getFirst(), admin.getId())).isOne();
        mvc.perform(get(PATH).param("placeId", Long.toString(placeId)).cookie(session.cookies()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].candidates.length()").value(5));
        // Reload the operating info after the test fixture changed it through JDBC.
        em.clear();
        mvc.perform(get("/api/v1/places/{id}", placeId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.operatingInfo.operatingHours").value("09:00"))
                .andExpect(jsonPath("$.operatingInfo.feeInfo").value("60,000원"))
                .andExpect(jsonPath("$.verifiedDetails.prices[0].amountKrw").value(60000));
        String approval = """
                {"decision":"APPROVED","officialSourceUrl":"https://example.com/official","checkedAt":"%s","officialEvidenceConfirmed":true}
                """.formatted(now);
        for (String field : List.of("feeInfo", "booking", "restriction", "operatingHours")) {
            long candidateId = jdbc.queryForObject(
                    "SELECT candidate_id FROM place_operating_change_candidate WHERE place_id=? AND field_name=?",
                    Long.class, placeId, field);
            resolve(session, candidateId, approval).andExpect(status().isNoContent());
        }
        long rejectedId = jdbc.queryForObject(
                "SELECT candidate_id FROM place_operating_change_candidate WHERE place_id=? AND field_name='restDays'",
                Long.class, placeId);
        resolve(session, rejectedId, """
                {"decision":"REJECTED","reason":"공식 안내에 따르면 월요일 휴무 유지"}
                """).andExpect(status().isNoContent());
        em.clear();
        mvc.perform(get("/api/v1/places/{id}", placeId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.verifiedDetails.operating.operatingHours").value("10:00"))
                .andExpect(jsonPath("$.operatingInfo.restDays").value("매주 월요일"))
                .andExpect(jsonPath("$.verifiedDetails.operating.feeInfo").value("65,000원"))
                .andExpect(jsonPath("$.verifiedDetails.operating.booking").value("온라인 예약"))
                .andExpect(jsonPath("$.verifiedDetails.operating.restriction").value("만 7세 이상"))
                .andExpect(jsonPath("$.verifiedDetails.prices").isEmpty());
        mvc.perform(get("/api/v1/places/{id}", emptyId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.operatingInfo.operatingHours").value("09:00"));
        mvc.perform(get("/api/v1/places/{id}/verified-details", placeId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.prices").isEmpty());
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM place_verification_audit WHERE place_id=? AND action='FEE_CHANGED'
                """, Long.class, placeId)).isEqualTo(1);
        LocalDate visitDate = now.toLocalDate().plusDays(1);
        jdbc.update("""
                INSERT INTO place_price(place_id,price_kind,price_basis,amount_krw,source_kind,source_url,
                    checked_at,valid_from,valid_until)
                VALUES (?,'ADMISSION','NORMAL',65000,'OFFICIAL_WEBSITE','https://example.com/official',?,?,?)
                """, placeId, now, now.toLocalDate(), visitDate.plusDays(1));
        long priceId = jdbc.queryForObject("SELECT MAX(price_id) FROM place_price WHERE place_id=?", Long.class, placeId);
        String priceIdRevision = jdbc.queryForObject("SELECT review_revision FROM place_price_review_state WHERE price_id=?",String.class,priceId);
        mvc.perform(patch("/api/v1/admin/places/{id}/prices/{priceId}/review", placeId, priceId)
                .cookie(session.cookies()).header(session.header(), session.token()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"VERIFIED\",\"revision\":\"" + priceIdRevision + "\"}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/places").param("query", facilityName))
                .andExpect(jsonPath("$.items[0].pricePreview").value("기본 입장료 65,000원"));
        mvc.perform(get("/api/v1/places/{id}/verified-details", placeId).param("visitDate", visitDate.toString()))
                .andExpect(jsonPath("$.prices[0].amountKrw").value(65000));
        jdbc.update("UPDATE place_price SET review_due_at=? WHERE price_id=?", now.minusSeconds(1), priceId);
        mvc.perform(get("/api/v1/places").param("query", facilityName))
                .andExpect(jsonPath("$.items[0].id").value(placeId))
                .andExpect(jsonPath("$.items[0].pricePreview").doesNotExist());
        mvc.perform(get("/api/v1/places/{id}/verified-details", placeId).param("visitDate", visitDate.toString()))
                .andExpect(jsonPath("$.prices").isEmpty());
        jdbc.update("UPDATE place_detail_fact SET review_due_at=? WHERE place_id=? AND field_key='feeInfo'", now.minusSeconds(1), placeId);
        mvc.perform(get("/api/v1/places/{id}/verified-details", placeId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.operating.feeInfo").doesNotExist());
        verification.expire();
        assertThat(jdbc.queryForObject("SELECT verification_status FROM place_detail_fact WHERE place_id=? AND field_key='feeInfo'",
                String.class, placeId)).isEqualTo("NEEDS_REVIEW");
    }

    @Test
    @DisplayName("일반 회원은 처리할 수 없고 오래된 후보는 승인 대신 사유를 남겨 반려할 수 있다")
    void preventsStaleApprovalAndRequiresReasonForRejection() throws Exception {
        var admin = members.saveAndFlush(Member.createAdmin("reject@example.com", "운영자", passwords.encode(PASSWORD)));
        var member = members.saveAndFlush(new Member("reject-member@example.com", "회원", passwords.encode(PASSWORD)));
        long placeId = place("411", PlacePublishStatus.PUBLISHED);
        addCandidate(placeId, "10:00", false);
        long candidateId = candidateId(placeId);
        jdbc.update("UPDATE place_operating_info SET operating_hours = '11:00' WHERE place_id = ?", placeId);

        String approval = """
                {"decision":"APPROVED","officialSourceUrl":"https://example.com/official","checkedAt":"%s","officialEvidenceConfirmed":true}
                """.formatted(java.time.LocalDateTime.now().withNano(0));
        resolve(login(member), candidateId, approval).andExpect(status().isForbidden());
        var adminSession = login(admin);
        resolve(adminSession, candidateId, approval).andExpect(status().isConflict());
        resolve(adminSession, candidateId, """
                {"decision":"REJECTED","reason":" "}
                """).andExpect(status().isBadRequest());
        resolve(adminSession, candidateId, """
                {"decision":"REJECTED","reason":"공식 안내와 불일치"}
                """).andExpect(status().isNoContent());

        assertThat(jdbc.queryForMap("""
                SELECT decision, resolution_reason FROM place_operating_change_candidate WHERE candidate_id = ?
                """, candidateId)).containsEntry("decision", "REJECTED").containsEntry("resolution_reason", "공식 안내와 불일치");
        assertThat(jdbc.queryForObject("SELECT operating_hours FROM place_operating_info WHERE place_id = ?",
                String.class, placeId)).isEqualTo("11:00");
        em.clear();
        mvc.perform(get("/api/v1/places/{id}", placeId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.operatingInfo.operatingHours").value("11:00"))
                .andExpect(jsonPath("$.verifiedDetails.operating.operatingHours").doesNotExist());
    }

    @Test
    @DisplayName("정기 비교는 변경 후보를 검수 목록에 등록하고 새 실행 객체도 DB 위치부터 재개한다")
    void resumesFromTheStoredCursorAndMakesChangesVisibleToAdmins() throws Exception {
        var admin = members.saveAndFlush(Member.createAdmin("scheduler@example.com", "운영자", passwords.encode(PASSWORD)));
        long first = place("420", PlacePublishStatus.PUBLISHED);
        long manual = place("422", PlacePublishStatus.PUBLISHED);
        jdbc.update("UPDATE place_operating_info SET source_content_id = NULL, source_url = NULL WHERE place_id = ?", manual);
        long unlisted = place("423", PlacePublishStatus.PUBLISHED);
        jdbc.update("DELETE FROM place_activity WHERE place_id = ?", unlisted);
        place("421", PlacePublishStatus.PUBLISHED);
        changeReader.updateScheduledCursor(first - 1);
        var client = mock(TourApiOperatingClient.class);
        when(client.getOperatingInfo("420")).thenReturn(new TourOperatingSnapshot("420", "10:00", null, null));
        when(client.getOperatingInfo("421")).thenReturn(new TourOperatingSnapshot("421", "09:00", null, null));

        new TourOperatingComparisonScheduler(changeReader, candidateStore, client, 1).compareAndSave();
        assertThat(changeReader.findScheduledCursor()).isEqualTo(first);
        verify(client).getOperatingInfo("420");
        verifyNoMoreInteractions(client);

        new TourOperatingComparisonScheduler(changeReader, candidateStore, client, 1).compareAndSave();
        verify(client).getOperatingInfo("421");
        assertThat(changeReader.findScheduledCursor()).isZero();
        mvc.perform(get(PATH).cookie(login(admin).cookies()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].placeId").value(first))
                .andExpect(jsonPath("$.items[0].candidates[0].newValue").value("10:00"));
        assertThat(jdbc.queryForObject("SELECT operating_hours FROM place_operating_info WHERE place_id = ?", String.class,
                first)).isEqualTo("09:00");
    }

    private long candidateId(long placeId) {
        return jdbc.queryForObject("SELECT candidate_id FROM place_operating_change_candidate WHERE place_id = ?",
                Long.class, placeId);
    }

    private ResultActions resolve(AuthTestClient session, long candidateId, String input) throws Exception {
        return mvc.perform(session.csrf(patch(PATH + "/{id}/resolution", candidateId))
                .contentType(MediaType.APPLICATION_JSON).content(input));
    }

    private long place(String contentId, PlacePublishStatus status) {
        var target = new TourImportTarget(contentId, "테스트 시설", "워터파크", List.of("워터파크"));
        long id = placeWriter.save(new TourApiNormalizer()
                .normalize(target, TourApiTests.place(contentId, "126.1", ""))).placeId();
        jdbc.update("UPDATE place SET publish_status = ? WHERE place_id = ?", status.getCode(), id);
        operatingWriter.saveInitial(new TourOperatingSnapshot(contentId, "09:00", null, null));
        return id;
    }

    private void addCandidate(long placeId, String value, boolean resolved) {
        addCandidate(placeId, "operatingHours", "09:00", value, resolved);
    }

    private void addCandidate(long placeId, String field, String previousValue, String value, boolean resolved) {
        jdbc.update("""
                INSERT INTO place_operating_change_candidate (place_id, field_name, previous_value, new_value,
                    previous_source_url, new_source_url, values_hash, detected_at, resolved_at)
                VALUES (?, ?, ?, ?, 'https://example.com/previous',
                    'https://www.data.go.kr/data/15101578/openapi.do', UNHEX(SHA2(?, 256)),
                    '2026-11-26 09:00:00', CASE WHEN ? THEN CURRENT_TIMESTAMP ELSE NULL END)
                """, placeId, field, previousValue, value, value, resolved);
    }

    private AuthTestClient login(Member member) throws Exception {
        var client = AuthTestClient.create(mvc);
        client.login(member.getEmail(), PASSWORD);
        return client;
    }
}
