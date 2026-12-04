package com.outpick.domain.place;

import com.outpick.domain.member.AuthTestClient;
import com.outpick.domain.place.service.RecommendationService;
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
import static org.hamcrest.Matchers.*;

@SpringBootTest(properties="spring.jpa.hibernate.ddl-auto=validate")
@AutoConfigureMockMvc @Testcontainers @Transactional
class RecommendationApiTests {
    @Container @ServiceConnection static MySQLContainer mysql=new MySQLContainer("mysql:8.4.13");
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    private long insert(String sql,Object...args){jdbc.update(sql,args);return jdbc.queryForObject("SELECT LAST_INSERT_ID()",Long.class);}
    private long category(String name){return insert("INSERT INTO activity_category(name) VALUES(?)",name);}
    private long place(long category,String name,int visibility,double latitude) {
        long region=insert("INSERT INTO region(name) VALUES('추천 테스트 지역')");
        long place=insert("INSERT INTO place(region_id,name,publish_status,latitude,longitude) VALUES(?,?,?,?,127)",region,name,visibility,latitude);
        String type=jdbc.queryForObject("SELECT name FROM activity_category WHERE activity_category_id=?",String.class,category);
        long activity=insert("INSERT INTO activity_type(activity_category_id,name) VALUES(?,?)",category,type);
        insert("INSERT INTO place_activity(place_id,activity_type_id) VALUES(?,?)",place,activity);
        return place;
    }
    private AuthTestClient auth(String email)throws Exception{var client=AuthTestClient.create(mvc);client.signup(email,"password123","추천 회원");client.login(email,"password123");return client;}
    private void save(AuthTestClient client,String ids,int expected)throws Exception {
        mvc.perform(client.csrf(put("/api/v1/members/me/interests")).contentType(MediaType.APPLICATION_JSON).content("{\"categoryIds\":"+ids+"}")).andExpect(status().is(expected));
    }
    @Test
    void cachedGuestRankingRechecksPublicationAndRefills() throws Exception {
        long cat = category("스키");
        long first = place(cat, "첫 장소", 1, 37);
        long second = place(cat, "다음 장소", 1, 38);
        var path = "/api/v1/places/recommendations?limit=1&categoryId=" + cat;
        mvc.perform(get(path)).andExpect(jsonPath("$.items[0].id").value(first));
        jdbc.update("UPDATE place SET publish_status=0 WHERE place_id=?", first);
        mvc.perform(get(path)).andExpect(jsonPath("$.items[0].id").value(second));
        jdbc.update("DELETE FROM place_activity WHERE place_id=?", second);
        mvc.perform(get(path)).andExpect(jsonPath("$.items",hasSize(0)));
    }

    @Test @DisplayName("관심 종목 중복·없는 카테고리를 거부하고 다른 회원의 관심은 바꾸지 않는다")
    void preferences()throws Exception {
        long cat=category("스키");var a=auth("interest-a@example.com");var b=auth("interest-b@example.com");
        save(a,"["+cat+"]",200);save(a,"["+cat+","+cat+"]",400);save(a,"[9999999]",400);
        mvc.perform(b.auth(get("/api/v1/members/me/interests"))).andExpect(jsonPath("$.categoryIds",hasSize(0)));
        save(a,"[]",200);mvc.perform(a.auth(get("/api/v1/members/me/interests"))).andExpect(jsonPath("$.categoryIds",hasSize(0)));
        mvc.perform(put("/api/v1/members/me/interests").contentType(MediaType.APPLICATION_JSON).content("{\"categoryIds\":[]}")).andExpect(status().isForbidden());
    }
    @Test @DisplayName("위치 없는 비회원 추천은 공개 장소만 중복 없이 반환한다")
    void anonymous()throws Exception {
        long cat=category("스키");long visible=place(cat,"추천 공개",1,37);place(cat,"추천 비공개",0,38);
        mvc.perform(get("/api/v1/places/recommendations").param("categoryId",""+cat))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items",hasSize(1))).andExpect(jsonPath("$.items[0].id").value(visible))
            .andExpect(jsonPath("$.items[0].recommendationType").value("POPULAR")).andExpect(jsonPath("$.items[0].distanceKm").isEmpty());
        mvc.perform(get("/api/v1/places/recommendations").param("latitude","37")).andExpect(status().isBadRequest());
    }
    @Test @DisplayName("관심 변경을 즉시 반영하고 관심 부족 결과는 인기 보완으로 구분한다")
    void personalization()throws Exception {
        long ski=category("스키"),water=category("워터파크");long p1=place(ski,"추천 스키",1,37);long p2=place(water,"추천 물놀이",1,38);
        var member=auth("personalized@example.com");save(member,"["+ski+"]",200);
        mvc.perform(member.auth(get("/api/v1/places/recommendations")).param("limit","2"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(p1)).andExpect(jsonPath("$.items[0].recommendationType").value("PERSONALIZED"))
            .andExpect(jsonPath("$.items[1].recommendationType").value("POPULAR_FALLBACK"));
        save(member,"["+water+"]",200);
        mvc.perform(member.auth(get("/api/v1/places/recommendations")).param("limit","1"))
            .andExpect(jsonPath("$.items[0].id").value(p2));
    }
    @Test @DisplayName("같은 종목의 가까운 장소를 우선하고 동일 점수는 장소 ID로 정렬한다")
    void distance()throws Exception {
        long cat=category("스키");long near=place(cat,"가까운 장소",1,37);place(cat,"먼 장소",1,39);
        mvc.perform(get("/api/v1/places/recommendations").param("categoryId",""+cat).param("latitude","37").param("longitude","127"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value(near));
    }
    @Test @DisplayName("누락 요소 가중치를 재정규화하고 모든 값 누락에도 안전한 점수를 반환한다")
    void scores(){
        assertThat(RecommendationService.normalizedScore(1.,null,.5,0.,.4,.3,.2,.1)).isCloseTo(5./7,org.assertj.core.data.Offset.offset(.000001));
        assertThat(RecommendationService.normalizedScore(null,null,1.,0.,.4,.3,.2,.1)).isCloseTo(2./3,org.assertj.core.data.Offset.offset(.000001));
        assertThat(RecommendationService.normalizedScore(null,null,null,null,.4,.3,.2,.1)).isZero();
    }
    @Test @DisplayName("실내외 복합 시설은 실내와 실외 필터 모두에서 검색된다")
    void bothEnvironments()throws Exception {
        long cat=category("스키");long id=place(cat,"복합 환경 테스트",1,37);
        jdbc.update("UPDATE place_activity SET environment_type='BOTH' WHERE place_id=?",id);
        long type=jdbc.queryForObject("SELECT activity_type_id FROM place_activity WHERE place_id=?",Long.class,id);
        for(String environment:new String[]{"INDOOR","OUTDOOR"})mvc.perform(get("/api/v1/places").param("activityTypeIds",""+type).param("environmentType",environment))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items",hasSize(1))).andExpect(jsonPath("$.items[0].id").value(id));
    }
    @Test @DisplayName("여러 관심 종목은 균형 있게 포함하고 동일 점수에서 확인된 휴업을 뒤로 보낸다")
    void diversityAndClosure()throws Exception {
        long ski=category("스키"),water=category("워터파크");long closed=place(ski,"휴업 테스트",1,37);
        jdbc.update("UPDATE place SET operation_status='SUSPENDED' WHERE place_id=?",closed);
        long open=place(ski,"상태 미확인",1,37);place(ski,"다른 스키",1,37);long other=place(water,"다른 종목",1,37);
        var member=auth("diverse@example.com");save(member,"["+ski+","+water+"]",200);
        mvc.perform(member.auth(get("/api/v1/places/recommendations")).param("limit","2"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.items[*].id",containsInAnyOrder((int)open,(int)other)));
    }
    @Test @DisplayName("스노클링 카테고리는 숨기되 다른 종목과 연결된 장소 및 기존 데이터는 보존한다")
    void removedCategory()throws Exception {
        long snorkel=category("스노클링"),beach=category("해수욕장");long hidden=place(snorkel,"제거 카테고리 전용",1,37),shared=place(beach,"해수욕장 복합 장소",1,37);
        long type=jdbc.queryForObject("SELECT activity_type_id FROM place_activity WHERE place_id=?",Long.class,hidden);
        jdbc.update("INSERT INTO place_activity(place_id,activity_type_id) VALUES(?,?)",shared,type);
        mvc.perform(get("/api/v1/places/filters")).andExpect(jsonPath("$.categories[?(@.name=='스노클링')]",hasSize(0)));
        mvc.perform(get("/api/v1/places/"+hidden)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/places/"+shared)).andExpect(status().isOk()).andExpect(jsonPath("$.activities[?(@.activityTypeName=='스노클링')]",hasSize(0)));
        mvc.perform(get("/api/v1/places").param("activityTypeIds",""+type)).andExpect(jsonPath("$.items",hasSize(0)));
        var member=auth("removed-category@example.com");save(member,"["+snorkel+"]",400);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM place WHERE place_id=?",Long.class,hidden)).isEqualTo(1);
    }
}
