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
    @Test @DisplayName("팀원 제보 저장 구조에서도 탈퇴 회원의 제보를 익명화한다")
    void withdrawalAnonymizesCanonicalReports() throws Exception {
        long place=place();var owner=member("report-owner@example.com");
        mvc.perform(owner.csrf(post("/api/v1/places/"+place+"/reports")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"reason\":\"개인정보가 포함된 제보\"}")).andExpect(status().isCreated());
        long id=jdbc.queryForObject("SELECT correction_request_id FROM correction_request WHERE place_id=?",Long.class,place);
        entityManager.clear();
        mvc.perform(owner.csrf(delete("/api/v1/members/me")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"password\":\"password123\",\"confirmed\":true}")).andExpect(status().isOk());
        entityManager.flush();
        assertThat(jdbc.queryForObject("SELECT reason FROM correction_request WHERE correction_request_id=?",String.class,id)).isEqualTo("탈퇴한 회원의 제보입니다.");
        assertThat(jdbc.queryForObject("SELECT requester_id FROM correction_request WHERE correction_request_id=?",Long.class,id)).isNull();
    }
}
