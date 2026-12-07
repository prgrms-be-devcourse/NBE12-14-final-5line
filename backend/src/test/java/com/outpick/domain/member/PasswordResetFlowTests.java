package com.outpick.domain.member;

import com.outpick.domain.member.repository.MemberRepository;
import com.outpick.domain.member.repository.PasswordResetTokenRepository;
import com.outpick.domain.member.service.MemberService;
import com.outpick.global.error.BusinessException;
import java.util.regex.Pattern;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"spring.jpa.hibernate.ddl-auto=validate", "management.health.mail.enabled=false"})
@AutoConfigureMockMvc
@Testcontainers
class PasswordResetFlowTests {
    @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
    @Autowired com.outpick.domain.member.service.LoginAttemptLimiter keys;

    @Test
    @DisplayName("서로 다른 서버도 같은 계정의 요청 한도를 공유한다")
    void budgetsShareCountersAcrossInstances() {
        var first = new com.outpick.domain.member.service.AuthRequestBudget(jdbc, keys, 1, 15);
        var second = new com.outpick.domain.member.service.AuthRequestBudget(jdbc, keys, 1, 15);
        var tx = new org.springframework.transaction.support.TransactionTemplate(transactions);
        for (int attempt = 0; attempt < 4; attempt++) {
            var server = attempt % 2 == 0 ? first : second;
            var address = "fixture-address-" + attempt;
            tx.executeWithoutResult(ignored -> server.admit("fixture", "shared@example.test", address));
        }
        assertThatThrownBy(() -> tx.executeWithoutResult(ignored ->
                second.admit("fixture", "SHARED@example.test", "other-fixture-address")))
                .isInstanceOf(BusinessException.class);
    }

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4.13");

    @Autowired MockMvc mvc;
    @Autowired com.outpick.domain.member.service.PasswordResetService resets;
    @Autowired MemberRepository members;
    @Autowired MemberService memberService;
    @Autowired PasswordResetTokenRepository tokens;
    @MockitoBean JavaMailSender sender;

    @Test
    @DisplayName("서로 다른 두 재설정 링크를 동시에 사용하면 한 건만 성공한다")
    void concurrentSiblingLinks() throws Exception {
        String email = "race-reset@example.com";
        AuthTestClient.create(mvc).signup(email, "old-password", "테스터");
        String a = resets.request(email).orElseThrow().token();
        String b = resets.request(email).orElseThrow().token();
        var start = new java.util.concurrent.CyclicBarrier(2);
        try (var pool = java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var results = java.util.stream.Stream.of(a,b).map(token -> pool.submit(() -> {
                start.await(10, java.util.concurrent.TimeUnit.SECONDS);
                try {
                    resets.confirm(new com.outpick.domain.member.dto.PasswordResetConfirmRequest(token, "new-password", "new-password"));
                    return true;
                } catch (BusinessException invalid) {
                    return false;
                }
            })).toList();
            assertThat(java.util.List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(true,false);
        }
        assertThat(resets.isValid(a) || resets.isValid(b)).isFalse();
    }

    @Test
    @DisplayName("비밀번호 재설정 요청의 동일 응답, 일회용 토큰, 이전 세션 차단을 검증한다")
    void resetIsSingleUseAndRevokesOldSessionWithoutRevealingUnknownEmail() throws Exception {
        var client = AuthTestClient.create(mvc);
        client.signup("reset@example.com", "old-pass", "tester");
        client.login("reset@example.com", "old-pass");

        String unknownResponse = mvc.perform(client.csrf(post("/api/v1/auth/password-reset/request"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"unknown@example.com\"}"))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String knownResponse = mvc.perform(client.csrf(post("/api/v1/auth/password-reset/request"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"reset@example.com\"}"))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        assertThat(knownResponse).isEqualTo(unknownResponse);

        var captor = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender, timeout(5000)).send(captor.capture());
        String body = captor.getValue().getText();
        var matcher = Pattern.compile("/reset-password/#token=([A-Za-z0-9_-]{43})").matcher(body);
        assertThat(matcher.find()).isTrue();
        String rawToken = matcher.group(1);
        assertThat(tokens.findAll().stream().filter(t -> t.getMember().getId().equals(members.findByEmail("reset@example.com").orElseThrow().getId())).toList()).hasSize(1)
                .allSatisfy(token -> assertThat(token.getTokenHash()).isNotEqualTo(rawToken));

        String sibling = resets.request("reset@example.com").orElseThrow().token();
        mvc.perform(get("/api/v1/auth/password-reset/validate").param("token", rawToken))
                .andExpect(status().isMethodNotAllowed());
        mvc.perform(client.auth(post("/api/v1/auth/password-reset/validate"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"" + rawToken + "\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(client.csrf(post("/api/v1/auth/password-reset/validate"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"" + rawToken + "\"}"))
                .andExpect(status().isNoContent())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Cache-Control", "no-store"));
        mvc.perform(client.csrf(post("/api/v1/auth/password-reset/confirm"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + rawToken
                                + "\",\"newPassword\":\"short\",\"newPasswordConfirmation\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
        mvc.perform(client.csrf(post("/api/v1/auth/password-reset/validate"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"" + rawToken + "\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(client.csrf(post("/api/v1/auth/password-reset/confirm"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + rawToken
                                + "\",\"newPassword\":\"new-pass\",\"newPasswordConfirmation\":\"new-pass\"}"))
                .andExpect(status().isOk());

        assertThat(resets.isValid(sibling)).isFalse();
        mvc.perform(client.auth(get("/api/v1/members/me"))).andExpect(status().isUnauthorized());
        mvc.perform(client.csrf(post("/api/v1/auth/refresh"))).andExpect(status().isUnauthorized());
        mvc.perform(client.csrf(post("/api/v1/auth/password-reset/validate"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"token\":\"" + rawToken + "\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("RESET_LINK_INVALID"));
        assertThatThrownBy(() -> memberService.authenticate("reset@example.com", "old-pass"))
                .isInstanceOf(BusinessException.class);
        assertThat(memberService.authenticate("reset@example.com", "new-pass").getId())
                .isEqualTo(members.findByEmail("reset@example.com").orElseThrow().getId());
    }
}
