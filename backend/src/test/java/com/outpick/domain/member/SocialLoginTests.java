package com.outpick.domain.member;

import com.outpick.domain.member.repository.MemberRepository;
import com.outpick.domain.member.security.MemberPrincipal;
import com.outpick.domain.member.service.SocialMemberService;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.jpa.hibernate.ddl-auto=validate", "GOOGLE_CLIENT_ID=test-google", "GOOGLE_CLIENT_SECRET=test-secret",
        "KAKAO_CLIENT_ID=test-kakao", "KAKAO_CLIENT_SECRET=test-secret",
        "outpick.social.unlink-poll=1h", "NAVER_CLIENT_ID=test-naver", "NAVER_CLIENT_SECRET=test-secret"
})
@AutoConfigureMockMvc
@Testcontainers
class SocialLoginTests {
    private static final String BASE = "/api/v1/auth/social";
    private static final String CALLBACK = "/login/oauth2/code";
    @Container @ServiceConnection static MySQLContainer mysql = new MySQLContainer("mysql:8.4.13");

    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired org.springframework.core.env.Environment env;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
    @Autowired com.outpick.domain.member.security.SocialUnlinkJobs jobs;
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    com.outpick.domain.member.security.ProviderRevocation revocation;
    @Autowired MockMvc mvc;
    @Autowired SocialMemberService socialMembers;
    @Autowired MemberRepository members;

    @Test
    @DisplayName("구글 인가 요청에 state와 S256 PKCE가 있고 취소 시 원래 장소로 돌아갈 수 있다")
    void googleAuthorizationAndCancellation() throws Exception {
        mvc.perform(get(BASE + "/providers")).andExpect(status().isOk())
                .andExpect(jsonPath("$", org.hamcrest.Matchers.contains("google", "kakao", "naver")));
        var started = mvc.perform(get(BASE + "/authorize/google").servletPath(BASE + "/authorize/google")
                        .param("next", "/places/detail/?id=160"))
                .andExpect(status().is3xxRedirection()).andReturn();
        var provider = UriComponentsBuilder.fromUriString(started.getResponse().getRedirectedUrl()).build();
        var parameters = provider.getQueryParams();
        assertThat(provider.getHost()).isEqualTo("accounts.google.com");
        assertThat(parameters.getFirst("code_challenge_method")).isEqualTo("S256");
        assertThat(parameters.getFirst("code_challenge")).isNotBlank();
        String state = UriUtils.decode(parameters.getFirst("state"), StandardCharsets.UTF_8);
        assertThat(state).isNotBlank();
        var session = (MockHttpSession) started.getRequest().getSession(false);
        var cancelled = mvc.perform(get(CALLBACK + "/google").servletPath(CALLBACK + "/google")
                        .session(session).param("error", "access_denied").param("state", state))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse();
        assertThat(URI.create(cancelled.getRedirectedUrl()).getQuery()).contains("social=cancelled", "next=/places/detail/?id=160");
        assertThat(cancelled.getCookie("outpick_access")).isNull();
    }

    @Test
    @DisplayName("카카오는 닉네임만 요청하고 상태가 맞지 않으면 로그인하지 않는다")
    void kakaoScopeAndState() throws Exception {
        var started = mvc.perform(get(BASE + "/authorize/kakao").servletPath(BASE + "/authorize/kakao")
                        .param("next", "//example.invalid/redirect"))
                .andExpect(status().is3xxRedirection()).andReturn();
        var provider = UriComponentsBuilder.fromUriString(started.getResponse().getRedirectedUrl()).build();
        assertThat(provider.getHost()).isEqualTo("kauth.kakao.com");
        assertThat(provider.getQueryParams().getFirst("scope")).isEqualTo("profile_nickname");
        assertThat(provider.getQueryParams().getFirst("code_challenge_method")).isEqualTo("S256");
        String state = UriUtils.decode(provider.getQueryParams().getFirst("state"), StandardCharsets.UTF_8);
        var session = (MockHttpSession) started.getRequest().getSession(false);
        var rejected = mvc.perform(get(CALLBACK + "/kakao").servletPath(CALLBACK + "/kakao")
                        .session(session).param("code", "unused").param("state", state + "different"))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse();
        assertThat(rejected.getRedirectedUrl()).isEqualTo("http://localhost:3000/login/?social=failed");
        assertThat(rejected.getCookie("outpick_access")).isNull();

        var cancelled = mvc.perform(get(CALLBACK + "/kakao").servletPath(CALLBACK + "/kakao")
                        .session(session).param("error", "access_denied").param("state", state))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse();
        assertThat(cancelled.getRedirectedUrl()).isEqualTo("http://localhost:3000/login/?social=cancelled&next=/");
        mvc.perform(post(BASE + "/withdraw")).andExpect(status().isForbidden());
        mvc.perform(post(BASE + "/withdraw/confirm")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("네이버는 openid 범위와 S256·nonce로 인증을 요청하고 취소 시 기존 탐색 주소로 복귀한다")
    void naverAuthorizationAndCancellation() throws Exception {
        var started = mvc.perform(get(BASE + "/authorize/naver").servletPath(BASE + "/authorize/naver")
                        .param("next", "/explore/?query=스키"))
                .andExpect(status().is3xxRedirection()).andReturn();
        var provider = UriComponentsBuilder.fromUriString(started.getResponse().getRedirectedUrl()).build();
        var parameters = provider.getQueryParams();
        assertThat(provider.getHost()).isEqualTo("nid.naver.com");
        assertThat(provider.getPath()).isEqualTo("/oauth2/authorize");
        assertThat(parameters.getFirst("scope")).isEqualTo("openid");
        assertThat(parameters.getFirst("code_challenge_method")).isEqualTo("S256");
        assertThat(parameters.getFirst("nonce")).isNotBlank();

        String state = UriUtils.decode(parameters.getFirst("state"), StandardCharsets.UTF_8);
        var session = (MockHttpSession) started.getRequest().getSession(false);
        var cancelled = mvc.perform(get(CALLBACK + "/naver").servletPath(CALLBACK + "/naver")
                        .session(session).param("error", "access_denied").param("state", state))
                .andExpect(status().is3xxRedirection()).andReturn().getResponse();
        assertThat(URI.create(cancelled.getRedirectedUrl()).getQuery()).contains("social=cancelled", "next=/explore/?query=스키");
        assertThat(cancelled.getCookie("outpick_access")).isNull();

        var naver = socialMembers.signIn("naver", "same-subject", "OUTPICK 회원");
        var google = socialMembers.signIn("google", "same-subject", "구글 회원");
        assertThat(naver.getId()).isNotEqualTo(google.getId());
        assertThat(naver.getEmail()).isNull();
        assertThat(naver.getPasswordHash()).isNull();
    }

    @Test
    @DisplayName("동일 소셜 식별자의 동시 가입은 한 계정으로 끝나며 이메일과 비밀번호를 만들지 않는다")
    void concurrentSignIn() throws Exception {
        var start = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var first = workers.submit(() -> {
                start.await();
                return socialMembers.signIn("kakao", "90120", "카카오 회원");
            });
            var second = workers.submit(() -> {
                start.await();
                return socialMembers.signIn("kakao", "90120", "카카오 회원");
            });
            start.countDown();
            var member = first.get(15, TimeUnit.SECONDS);
            assertThat(second.get(15, TimeUnit.SECONDS).getId()).isEqualTo(member.getId());
            assertThat(member.getRole().name()).isEqualTo("USER");
            assertThat(member.getEmail()).isNull();
            assertThat(member.getPasswordHash()).isNull();
        }
    }

    @Test
    void pendingUnlinkSurvivesWorkerReplacementAndRetriesWithoutMember() {
        var member = socialMembers.signIn("kakao", "90121", "테스트");
        var principal = new MemberPrincipal(member.getId(), member.getAuthVersion(), Instant.now().plusSeconds(120));
        String job = socialMembers.withdraw(principal, "kakao", "90121", "test-credential", Instant.now().plusSeconds(600));
        assertThat(members.existsById(member.getId())).isFalse();
        byte[] stored = jdbc.queryForObject("SELECT encrypted_payload FROM social_unlink_job WHERE id=?", byte[].class, job);
        assertThat(new String(stored, StandardCharsets.ISO_8859_1)).doesNotContain("test-credential", "90121");
        org.mockito.Mockito.when(revocation.revoke("kakao", "90121", "test-credential"))
                .thenThrow(new org.springframework.web.client.ResourceAccessException("test outage")).thenReturn(true);
        assertThat(jobs.process(job)).isFalse();
        assertThat(jobs.process(job)).isFalse();
        jdbc.update("UPDATE social_unlink_job SET available_at=CURRENT_TIMESTAMP WHERE id=?", job);
        var restartedWorker = new com.outpick.domain.member.security.SocialUnlinkJobs(jdbc, env, revocation, transactions);
        assertThat(restartedWorker.process(job)).isTrue();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM social_unlink_job WHERE id=?", Long.class, job)).isZero();
        org.mockito.Mockito.verify(revocation, org.mockito.Mockito.times(2)).revoke("kakao", "90121", "test-credential");
    }

    @Test
    void finalFailureAndExpiredJobsDropSecretsAndRemainVisibleToOperators() {
        for (String subject : java.util.List.of("90122", "90123")) {
            var member = socialMembers.signIn("kakao", subject, "테스트");
            var actor = new MemberPrincipal(member.getId(), member.getAuthVersion(), Instant.now().plusSeconds(120));
            String job = socialMembers.withdraw(actor, "kakao", subject, "test-credential", Instant.now().plusSeconds(600));
            if (subject.equals("90122")) {
                for (int i = 1; i <= 5; i++) {
                    jdbc.update("UPDATE social_unlink_job SET available_at=CURRENT_TIMESTAMP WHERE id=?", job);
                    assertThat(jobs.process(job)).isFalse();
                }
                org.mockito.Mockito.verify(revocation, org.mockito.Mockito.times(5)).revoke("kakao", subject, "test-credential");
            } else {
                jdbc.update("UPDATE social_unlink_job SET expires_at=CURRENT_TIMESTAMP WHERE id=?", job);
                jobs.retryDue();
                org.mockito.Mockito.verify(revocation, org.mockito.Mockito.never()).revoke("kakao", subject, "test-credential");
            }
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM social_unlink_job WHERE id=? AND status='FAILED' AND encrypted_payload IS NULL",
                    Long.class, job)).isOne();
        }
    }

    @Test
    void tabsCompleteInReverseOrderWithIndependentDestinationsAndCannotReuseState() throws Exception {
        var session = new MockHttpSession();
        var states = new java.util.ArrayList<String>();
        for (String path : java.util.List.of("/explore/", "/compare/")) {
            var response = mvc.perform(get(BASE + "/authorize/google").servletPath(BASE + "/authorize/google")
                    .session(session).param("next", path)).andReturn().getResponse();
            var query = UriComponentsBuilder.fromUriString(response.getRedirectedUrl()).build().getQueryParams();
            states.add(UriUtils.decode(query.getFirst("state"), StandardCharsets.UTF_8));
        }
        for (int index : java.util.List.of(1, 0)) {
            var callback = get(CALLBACK + "/google").servletPath(CALLBACK + "/google").session(session)
                    .param("state", states.get(index)).param("error", "access_denied");
            assertThat(mvc.perform(callback).andReturn().getResponse().getRedirectedUrl())
                    .endsWith(index == 1 ? "next=/compare/" : "next=/explore/");
            assertThat(mvc.perform(callback).andReturn().getResponse().getRedirectedUrl()).endsWith("/login/?social=failed");
        }
    }

    @Test
    @DisplayName("가입한 소셜 계정과 현재 인증 버전이 일치할 때만 탈퇴한다")
    void withdrawalRequiresSameIdentity() {
        var member = socialMembers.signIn("google", "withdrawal-subject", "구글 회원");
        var principal = new MemberPrincipal(member.getId(), member.getAuthVersion(), Instant.now().plusSeconds(30));
        assertThatThrownBy(() -> socialMembers.withdraw(principal, "google", "different-subject", "fixture", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(members.existsById(member.getId())).isTrue();
        socialMembers.withdraw(principal, "google", "withdrawal-subject", "fixture", null);
        assertThat(members.existsById(member.getId())).isFalse();
    }
}
