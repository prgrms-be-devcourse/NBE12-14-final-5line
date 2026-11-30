package com.outpick.domain.place;

import com.outpick.domain.member.AuthTestClient;
import com.outpick.domain.place.entity.Place;
import com.outpick.domain.place.entity.Region;
import com.outpick.domain.place.entity.PlacePublishStatus;
import com.outpick.domain.place.repository.PlaceRepository;
import com.outpick.domain.place.repository.RegionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties="spring.jpa.hibernate.ddl-auto=validate")
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class PlaceReportApiTests {
    @Container @ServiceConnection static MySQLContainer mysql=new MySQLContainer("mysql:8.4.13");
    @Autowired MockMvc mvc;
    @Autowired jakarta.persistence.EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlaceRepository places;
    @Autowired RegionRepository regions;
    private AuthTestClient member(String email) throws Exception {
        var auth=AuthTestClient.create(mvc);
        auth.signup(email,"password123","제보자");
        auth.login(email,"password123");
        return auth;
    }
    private long place() {
        var region=regions.save(Region.builder().name("제보 테스트 지역").build());
        return places.saveAndFlush(Place.builder().region(region).name("제보 테스트 장소").publishStatus(PlacePublishStatus.PUBLISHED).build()).getId();
    }
    @Test @DisplayName("본인 제보만 조회하며 운영자만 답변하고 완료 제보를 다시 처리할 수 없다")
    void reportLifecycle() throws Exception {
        long place=place();var owner=member("report-owner@example.com");var other=member("report-other@example.com");
        mvc.perform(owner.csrf(post("/api/v1/places/"+place+"/reports")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"category\":\"HOURS\",\"description\":\"운영시간이 변경됐습니다.\"}")).andExpect(status().isCreated());
        mvc.perform(owner.csrf(post("/api/v1/places/"+place+"/reports")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"category\":\"HOURS\",\"description\":\"동일 제보\"}")).andExpect(status().isConflict());
        mvc.perform(owner.auth(get("/api/v1/members/me/place-reports"))).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1));
        mvc.perform(other.auth(get("/api/v1/members/me/place-reports"))).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(0));
        mvc.perform(owner.auth(get("/api/v1/admin/place-reports"))).andExpect(status().isForbidden());
        var admin=member("report-admin@example.com");jdbc.update("UPDATE `user` SET role='ADMIN' WHERE email='report-admin@example.com'");entityManager.clear();
        long id=jdbc.queryForObject("SELECT report_id FROM place_error_report WHERE place_id=?",Long.class,place);
        mvc.perform(admin.csrf(patch("/api/v1/admin/place-reports/"+id)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"status\":\"RESOLVED\",\"memo\":\"공식 안내 확인 후 수정했습니다.\"}")).andExpect(status().isNoContent());
        mvc.perform(owner.auth(get("/api/v1/members/me/place-reports"))).andExpect(jsonPath("$.items[0].responseMemo").value("공식 안내 확인 후 수정했습니다."));
        mvc.perform(admin.csrf(patch("/api/v1/admin/place-reports/"+id)).contentType(MediaType.APPLICATION_JSON)
            .content("{\"status\":\"REJECTED\",\"memo\":\"다시 처리\"}")).andExpect(status().isConflict());
        mvc.perform(owner.csrf(delete("/api/v1/members/me")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"password\":\"password123\",\"confirmed\":true}")).andExpect(status().isOk());
        entityManager.flush();
        assertThat(jdbc.queryForObject("SELECT description FROM place_error_report WHERE report_id=?",String.class,id)).isEqualTo("탈퇴한 회원의 제보입니다.");
    }
    @Test @DisplayName("비로그인·CSRF 누락·빈 내용·위험한 링크 제보를 거부한다")
    void rejectsInvalidRequests() throws Exception {
        long place=place();var auth=member("report-invalid@example.com");String path="/api/v1/places/"+place+"/reports";
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
        mvc.perform(auth.csrf(post(path)).contentType(MediaType.APPLICATION_JSON).content("{\"category\":\"OTHER\",\"description\":\" \"}")).andExpect(status().isBadRequest());
        mvc.perform(auth.csrf(post(path)).contentType(MediaType.APPLICATION_JSON).content("{\"category\":\"OTHER\",\"description\":\"오류\",\"sourceUrl\":\"javascript:alert(1)\"}")).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM place_error_report WHERE place_id=?",Long.class,place)).isZero();
    }
}
