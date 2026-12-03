package com.outpick.domain.member.security;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SocialOAuthSecurityTests {
    @Test
    void checksProviderSpecificAcknowledgment() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var api = new ProviderRevocation(new MockEnvironment().withProperty("NAVER_CLIENT_ID", "test")
                .withProperty("NAVER_CLIENT_SECRET", "fixture"), builder.build());
        String kakao = "https://kapi.kakao.com/v1/user/unlink";
        server.expect(requestTo(kakao)).andRespond(withSuccess("{\"id\":42}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(kakao)).andRespond(withSuccess("{\"id\":43}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://nid.naver.com/oauth2/revoke")).andRespond(withSuccess());
        server.expect(requestTo("https://oauth2.googleapis.com/revoke")).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://nid.naver.com/oauth2/revoke"))
                .andRespond(withSuccess("{\"error\":\"invalid_client\"}", MediaType.APPLICATION_JSON));
        assertThat(api.revoke("kakao", "42", "fixture")).isTrue();
        assertThat(api.revoke("kakao", "42", "fixture")).isFalse();
        assertThat(api.revoke("naver", "subject", "fixture")).isTrue();
        assertThat(api.revoke("google", "subject", "fixture")).isTrue();
        assertThat(api.revoke("naver", "subject", "fixture")).isFalse();
        server.verify();
    }

    @Test
    void usesAuthenticationTimeFromIdTokenAndNeverIssueTime() {
        Instant now = Instant.now();
        for (var offset : new int[]{-301, -300, -12, 1}) {
            var id = new OidcIdToken("fixture", now, now.plusSeconds(600),
                    Map.of("sub", "subject", "auth_time", now.plusSeconds(offset)));
            assertThat(SocialLogin.recentlyAuthenticated(new DefaultOidcUser(Set.of(), id), now)).isEqualTo(offset == -12);
        }
        var missing = new OidcIdToken("fixture", now, now.plusSeconds(600), Map.of("sub", "subject"));
        assertThat(SocialLogin.recentlyAuthenticated(new DefaultOidcUser(Set.of(), missing), now)).isFalse();
    }

    @Test
    void withdrawalProofRequiresSameCurrentAccountAndCanOnlyBeConsumedOnce() throws Exception {
        var tokens = org.mockito.Mockito.mock(AuthTokenService.class);
        var members = org.mockito.Mockito.mock(com.outpick.domain.member.service.SocialMemberService.class);
        var worker = org.mockito.Mockito.mock(SocialUnlinkJobs.class);
        var env = new MockEnvironment();
        env.setActiveProfiles("test");
        env.setProperty("GOOGLE_CLIENT_ID", "client");
        env.setProperty("GOOGLE_CLIENT_SECRET", "fixture");
        var login = new SocialLogin(env, tokens, members,
                org.mockito.Mockito.mock(com.outpick.domain.member.service.AuthRequestBudget.class), worker);
        var req = new MockHttpServletRequest();
        var res = new MockHttpServletResponse();
        var principal = new MemberPrincipal(42L, 0L, Instant.now().plusSeconds(600));
        String start = login.prepareWithdrawal(req, principal, "google");
        req.setParameter("withdraw", start.substring(start.indexOf('=') + 1));
        req.setParameter("state", "withdraw-state");
        req.setServletPath("/login/oauth2/code/google");
        org.mockito.Mockito.when(tokens.isCurrent(req, principal)).thenReturn(true);
        var base = OAuth2AuthorizationRequest.authorizationCode().clientId("client").authorizationUri("https://provider.invalid/auth")
                .redirectUri("http://localhost/login/oauth2/code/google").state("withdraw-state").build();
        OAuth2AuthorizationRequest auth = org.springframework.test.util.ReflectionTestUtils.invokeMethod(
                login, "begin", req, "google", base);
        assertThat(auth.getAdditionalParameters()).containsKey("claims");
        var states = new PendingOAuthRequests(Clock.systemUTC());
        states.saveAuthorizationRequest(auth, req, res);
        states.removeAuthorizationRequest(req, res);
        var client = org.mockito.Mockito.mock(org.springframework.security.oauth2.client.OAuth2AuthorizedClient.class);
        var now = Instant.now();
        var expiry = now.plusSeconds(600);
        org.mockito.Mockito.when(client.getAccessToken()).thenReturn(new org.springframework.security.oauth2.core.OAuth2AccessToken(
                org.springframework.security.oauth2.core.OAuth2AccessToken.TokenType.BEARER, "fixture", now, expiry));
        req.setAttribute(SocialLogin.class.getName() + ".client", client);
        var user = new DefaultOidcUser(Set.of(), new OidcIdToken("fixture", now, expiry, Map.of("sub", "subject", "auth_time", now)));
        var social = new org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken(user, Set.of(), "google");
        org.mockito.Mockito.when(members.matches(principal, "google", "subject")).thenReturn(true);
        org.springframework.test.util.ReflectionTestUtils.invokeMethod(login, "succeed", req, res, social);
        assertThat(res.getRedirectedUrl()).endsWith("social=verified");
        org.mockito.Mockito.when(tokens.isCurrent(req, principal)).thenReturn(false);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> login.completeWithdrawal(req, new MockHttpServletResponse()))
                .isInstanceOf(IllegalArgumentException.class);
        org.mockito.Mockito.when(tokens.isCurrent(req, principal)).thenReturn(true);
        org.mockito.Mockito.when(members.withdraw(principal, "google", "subject", "fixture", expiry)).thenReturn("job");
        login.completeWithdrawal(req, new MockHttpServletResponse());
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> login.completeWithdrawal(req, new MockHttpServletResponse()))
                .isInstanceOf(IllegalArgumentException.class);
        org.mockito.Mockito.verify(members).withdraw(principal, "google", "subject", "fixture", expiry);
    }

    @Test
    void pendingRequestsAreBoundedSingleUseAndExpire() throws Exception {
        Instant now = Instant.now();
        var repository = new PendingOAuthRequests(Clock.fixed(now, ZoneOffset.UTC));
        var session = new MockHttpSession();
        var res = new MockHttpServletResponse();
        for (int i = 0; i < 9; i++) {
            var auth = OAuth2AuthorizationRequest.authorizationCode().clientId("test").authorizationUri("https://provider.invalid/auth")
                    .redirectUri("http://localhost/login/oauth2/code/google").state("state" + i).build();
            repository.saveAuthorizationRequest(auth, callback(session, i), res);
        }
        assertThat(repository.loadAuthorizationRequest(callback(session, 0))).isNull();
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Boolean> consume = () -> repository.removeAuthorizationRequest(callback(session, 7), res) != null;
            var futures = executor.invokeAll(java.util.List.of(consume, consume));
            assertThat(java.util.List.of(futures.get(0).get(), futures.get(1).get())).containsExactlyInAnyOrder(true, false);
        }
        var later = new PendingOAuthRequests(Clock.fixed(now.plusSeconds(300), ZoneOffset.UTC));
        assertThat(later.removeAuthorizationRequest(callback(session, 8), res)).isNull();
    }

    private MockHttpServletRequest callback(MockHttpSession session, int index) {
        var req = new MockHttpServletRequest();
        req.setSession(session);
        req.setServletPath("/login/oauth2/code/google");
        req.setParameter("state", "state" + index);
        return req;
    }
}
