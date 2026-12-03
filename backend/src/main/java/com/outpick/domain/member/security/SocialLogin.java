package com.outpick.domain.member.security;

import com.outpick.domain.member.service.AuthRequestBudget;
import com.outpick.domain.member.service.SocialMemberService;
import com.outpick.global.error.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.web.util.WebUtils;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriUtils;
import tools.jackson.databind.JsonNode;

@Component
public class SocialLogin {
    public static final String BASE = "/api/v1/auth/social";
    public static final String AUTHORIZE = BASE + "/authorize";
    public static final String CALLBACK = "/login/oauth2/code";
    private static final String WITHDRAWAL = SocialLogin.class.getName() + ".withdrawal";
    private static final String FLOW = SocialLogin.class.getName() + ".flow";
    private static final String WITHDRAWAL_PROOF = SocialLogin.class.getName() + ".withdrawal-proof";
    private static final String CLIENT = SocialLogin.class.getName() + ".client";
    private static final Duration LIFETIME = Duration.ofMinutes(5);
    private final List<ClientRegistration> registrations;
    private final String frontendOrigin;
    private final AuthTokenService tokens;
    private final SocialMemberService members;
    private final AuthRequestBudget budget;
    private final RestClient providerApi;
    private final SocialUnlinkJobs unlinks;

    public SocialLogin(Environment env, AuthTokenService tokens, SocialMemberService members, AuthRequestBudget budget, SocialUnlinkJobs unlinks) {
        this.unlinks = unlinks;
        this.tokens = tokens;
        this.members = members;
        this.budget = budget;
        boolean local = env.acceptsProfiles(Profiles.of("local", "test"));
        frontendOrigin = validateOrigin(env.getProperty("APP_PUBLIC_ORIGIN",
                local ? "http://localhost:3000" : "https://outpick.chocobe.shop"), local);
        String callbackOrigin = local ? "http://localhost:8080" : frontendOrigin;
        registrations = java.util.stream.Stream.of("google", "kakao", "naver")
                .map(provider -> registration(env, provider, callbackOrigin))
                .flatMap(java.util.Optional::stream).toList();

        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4)).build());
        factory.setReadTimeout(Duration.ofSeconds(4));
        providerApi = RestClient.builder().requestFactory(factory).build();
    }

    public List<String> providers() {
        return registrations.stream().map(ClientRegistration::getRegistrationId).toList();
    }

    public String prepareWithdrawal(HttpServletRequest request, MemberPrincipal principal, String provider) {
        if (!providers().contains(provider)) throw new IllegalArgumentException("Provider unavailable");
        String id = UUID.randomUUID().toString();
        var session = request.getSession();
        session.setMaxInactiveInterval((int) LIFETIME.toSeconds());
        session.removeAttribute(WITHDRAWAL_PROOF);
        session.setAttribute(WITHDRAWAL, new Withdrawal(id, principal, provider, Instant.now().plus(LIFETIME)));
        return AUTHORIZE + "/" + provider + "?withdraw=" + id;
    }

    public void configure(HttpSecurity http) throws Exception {
        if (registrations.isEmpty()) return;
        ClientRegistrationRepository clients = id -> registrations.stream()
                .filter(registration -> registration.getRegistrationId().equals(id)).findFirst().orElse(null);
        var resolver = new DefaultOAuth2AuthorizationRequestResolver(clients, AUTHORIZE);
        var requests = new PendingOAuthRequests(java.time.Clock.systemUTC());

        http.requestCache(cache -> cache.requestCache(new NullRequestCache()))
                .oauth2Login(login -> login
                        .clientRegistrationRepository(clients)
                        .authorizedClientRepository(new RequestAuthorizedClientRepository())
                        .authorizationEndpoint(endpoint -> endpoint
                                .authorizationRequestRepository(requests)
                                .authorizationRequestResolver(new OAuth2AuthorizationRequestResolver() {
                                    @Override
                                    public OAuth2AuthorizationRequest resolve(HttpServletRequest request) {
                                        if (!"GET".equals(request.getMethod())) return null;
                                        String path = request.getServletPath();
                                        if (!path.startsWith(AUTHORIZE + "/")) return null;
                                        String provider = path.substring(AUTHORIZE.length() + 1);
                                        if (clients.findByRegistrationId(provider) == null) return null;
                                        return resolve(request, provider);
                                    }

                                    @Override
                                    public OAuth2AuthorizationRequest resolve(HttpServletRequest request, String provider) {
                                        return begin(request, provider, resolver.resolve(request, provider));
                                    }
                                }))
                        .redirectionEndpoint(endpoint -> endpoint.baseUri(CALLBACK + "/*"))
                        .successHandler(this::succeed)
                        .failureHandler((request, response, error) -> finishFailure(request, response,
                                error instanceof org.springframework.security.oauth2.core.OAuth2AuthenticationException oauth
                                        && "access_denied".equals(oauth.getError().getErrorCode()) ? "cancelled" : "failed")));
    }

    private OAuth2AuthorizationRequest begin(HttpServletRequest request, String provider, OAuth2AuthorizationRequest authorization) {
        if (authorization == null) return null;
        try {
            budget.admitByAddress("social", request.getRemoteAddr());
        } catch (BusinessException limit) {
            throw new org.springframework.security.oauth2.core.OAuth2AuthenticationException("social_rate_limited");
        }
        String withdrawalId = request.getParameter("withdraw");
        var session = request.getSession();
        Withdrawal withdrawal = null;
        if (withdrawalId != null) {
            synchronized (WebUtils.getSessionMutex(session)) {
                Object pending = session.getAttribute(WITHDRAWAL);
                if (!(pending instanceof Withdrawal prepared) || !prepared.id().equals(withdrawalId)
                        || !prepared.provider().equals(provider) || !prepared.expiresAt().isAfter(Instant.now())
                        || !tokens.isCurrent(request, prepared.principal())) {
                    throw new org.springframework.security.oauth2.core.OAuth2AuthenticationException("social_withdrawal_invalid");
                }
                session.removeAttribute(WITHDRAWAL);
                withdrawal = prepared;
            }
        }
        Flow flow = new Flow(authorization.getState(), returnPath(request.getParameter("next")), withdrawal,
                Instant.now().plus(LIFETIME));
        var builder = OAuth2AuthorizationRequest.from(authorization).attributes(values -> values.put(FLOW, flow));
        var parameters = new java.util.LinkedHashMap<String, String>();
        if (provider.equals("google")) {
            parameters.put("prompt", "select_account");
            if (withdrawal != null) parameters.put("claims", "{\"id_token\":{\"auth_time\":{\"essential\":true}}}");
        } else if (withdrawal != null) {
            parameters.put("prompt", "login");
        }
        StringBuilder uri = new StringBuilder(authorization.getAuthorizationRequestUri());
        parameters.forEach((key, value) -> uri.append('&').append(key).append('=')
                .append(UriUtils.encode(value, StandardCharsets.UTF_8)));
        return builder.additionalParameters(values -> values.putAll(parameters)).authorizationRequestUri(uri.toString()).build();
    }

    static boolean recentlyAuthenticated(OidcUser user, Instant now) {
        Instant at = user.getIdToken().getClaimAsInstant("auth_time");
        return at != null && !at.isAfter(now) && at.isAfter(now.minus(LIFETIME));
    }

    private void succeed(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws java.io.IOException {
        Flow flow = flow(request);
        String destination;
        try {
            if (flow == null || !(authentication instanceof OAuth2AuthenticationToken social)) {
                throw new IllegalArgumentException("Missing authorization flow");
            }
            String provider = social.getAuthorizedClientRegistrationId();
            String subject = social.getPrincipal().getName();
            if (provider.equals("google") || provider.equals("naver")) {
                if (!(social.getPrincipal() instanceof OidcUser oidc)) throw new IllegalArgumentException("OIDC required");
                subject = oidc.getSubject();
            }
            if (!subject.matches("[A-Za-z0-9._:-]{1,255}") || (provider.equals("kakao") && !subject.matches("[0-9]+"))) {
                throw new IllegalArgumentException("Invalid social subject");
            }
            if (flow.withdrawal() != null) {
                Withdrawal withdrawal = flow.withdrawal();
                var session = request.getSession();
                if (!withdrawal.provider().equals(provider) || !members.matches(withdrawal.principal(), provider, subject))
                    throw new IllegalArgumentException("Social identity mismatch");
                if (provider.equals("google") && !recentlyAuthenticated((OidcUser) social.getPrincipal(), Instant.now())) {
                    finishFailure(request, response, "recent-login-required");
                    return;
                }
                var client = (OAuth2AuthorizedClient) request.getAttribute(CLIENT);
                session.setAttribute(WITHDRAWAL_PROOF, new WithdrawalProof(
                        withdrawal.principal(), provider, subject, client.getAccessToken().getTokenValue(),
                        client.getAccessToken().getExpiresAt(), Instant.now().plusSeconds(120)));
                redirect(response, "/mypage/?social=verified");
                return;
            } else {
                var member = members.signIn(provider, subject, nickname(social, request));
                tokens.issue(member, response);
                destination = flow.next();
            }
        } catch (RuntimeException failure) {
            finishFailure(request, response, "failed");
            return;
        }
        request.getSession().removeAttribute(WITHDRAWAL_PROOF);
        redirect(response, destination);
    }

    public boolean completeWithdrawal(HttpServletRequest request, HttpServletResponse response) {
        var session = request.getSession(false);
        if (session == null) throw new IllegalArgumentException("Missing social reauthentication");
        WithdrawalProof proof;
        synchronized (WebUtils.getSessionMutex(session)) {
            if (!(session.getAttribute(WITHDRAWAL_PROOF) instanceof WithdrawalProof verified)
                    || !verified.expiresAt().isAfter(Instant.now()) || !tokens.isCurrent(request, verified.principal())) {
                throw new IllegalArgumentException("Social reauthentication expired");
            }
            proof = verified;
            session.removeAttribute(WITHDRAWAL_PROOF);
        }
        String job = members.withdraw(proof.principal(), proof.provider(), proof.subject(), proof.accessToken(), proof.tokenExpiry());
        session.invalidate();
        tokens.clearCookies(response);
        try {
            return unlinks.process(job);
        } catch (org.springframework.dao.DataAccessException temporarilyUnavailable) {
            // Withdrawal and the durable job are already committed. The worker owns recovery.
            return false;
        }
    }

    private String providerToken(HttpServletRequest request) {
        return request.getAttribute(CLIENT) instanceof OAuth2AuthorizedClient client
                ? client.getAccessToken().getTokenValue() : null;
    }

    private void finishFailure(HttpServletRequest request, HttpServletResponse response, String status)
            throws java.io.IOException {
        Flow flow = flow(request);
        String destination = flow != null && flow.withdrawal() != null ? "/mypage/?social=" : "/login/?social=";
        String next = flow != null && flow.withdrawal() == null
                ? "&next=" + UriUtils.encodeQueryParam(flow.next(), StandardCharsets.UTF_8) : "";
        redirect(response, destination + status + next);
    }

    private Flow flow(HttpServletRequest request) {
        var consumed = PendingOAuthRequests.consumed(request);
        Flow flow = consumed == null ? null : consumed.getAttribute(FLOW);
        return flow != null && flow.state().equals(request.getParameter("state"))
                && flow.expiresAt().isAfter(Instant.now()) ? flow : null;
    }

    private void redirect(HttpServletResponse response, String path) throws java.io.IOException {
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.sendRedirect(frontendOrigin + path);
    }

    private String nickname(OAuth2AuthenticationToken user, HttpServletRequest request) {
        String provider = user.getAuthorizedClientRegistrationId();
        Object value = user.getPrincipal().getAttribute("name");
        if (provider.equals("naver")) {
            value = naverNickname(providerToken(request));
        } else if (provider.equals("kakao")) {
            Object account = user.getPrincipal().getAttribute("kakao_account");
            value = account instanceof java.util.Map<?, ?> fields && fields.get("profile") instanceof java.util.Map<?, ?> profile
                    ? profile.get("nickname") : null;
        }
        if (!(value instanceof String name) || name.isBlank()) return "OUTPICK 회원";
        String clean = name.replaceAll("\\p{Cntrl}", "").strip();
        if (clean.isEmpty()) return "OUTPICK 회원";
        return clean.substring(0, clean.offsetByCodePoints(0, Math.min(50, clean.codePointCount(0, clean.length()))));
    }

    private String naverNickname(String token) {
        if (token == null) return null;
        try {
            JsonNode result = providerApi.get().uri("https://openapi.naver.com/v1/nid/me")
                    .headers(headers -> headers.setBearerAuth(token)).retrieve().body(JsonNode.class);
            if (result == null || !"00".equals(result.path("resultcode").asText())) return null;
            JsonNode nickname = result.path("response").path("nickname");
            return nickname.isString() ? nickname.asText() : null;
        } catch (org.springframework.web.client.RestClientException unavailable) {
            return null;
        }
    }

    static String returnPath(String value) {
        if (value == null || value.length() > 2048 || !value.startsWith("/") || value.startsWith("//")) return "/";
        try {
            URI uri = URI.create(value);
            String rawPath = uri.getRawPath();
            if (uri.getRawAuthority() != null || rawPath == null || !uri.normalize().getRawPath().equals(rawPath)
                    || !rawPath.matches("/(?:explore|places|mypage|admin|compare)(?:/[a-zA-Z0-9/_-]*)?")) return "/";
            return value;
        } catch (IllegalArgumentException invalid) {
            return "/";
        }
    }

    private static String validateOrigin(String value, boolean local) {
        URI uri = URI.create(value);
        if (uri.getHost() == null || uri.getUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null
                || !uri.getPath().isEmpty() || !("https".equals(uri.getScheme())
                || local && "http".equals(uri.getScheme()) && "localhost".equals(uri.getHost()))) {
            throw new IllegalArgumentException("APP_PUBLIC_ORIGIN must be an origin");
        }
        return value;
    }

    private static java.util.Optional<ClientRegistration> registration(Environment env, String provider, String origin) {
        String prefix = provider.toUpperCase(java.util.Locale.ROOT);
        String id = env.getProperty(prefix + "_CLIENT_ID", "");
        String secret = env.getProperty(prefix + "_CLIENT_SECRET", "");
        if (id.isBlank() || secret.isBlank()) return java.util.Optional.empty();
        var registration = ClientRegistration.withRegistrationId(provider)
                .clientId(id).clientSecret(secret).clientName(provider)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri(origin + CALLBACK + "/" + provider)
                .clientSettings(ClientRegistration.ClientSettings.builder().requireProofKey(true).build());
        if (provider.equals("google")) {
            registration.scope("openid", "profile")
                    .issuerUri("https://accounts.google.com")
                    .authorizationUri("https://accounts.google.com/o/oauth2/v2/auth")
                    .tokenUri("https://oauth2.googleapis.com/token")
                    .jwkSetUri("https://www.googleapis.com/oauth2/v3/certs")
                    .userInfoUri("https://openidconnect.googleapis.com/v1/userinfo")
                    .userNameAttributeName("sub");
        } else if (provider.equals("naver")) {
            registration.scope("openid")
                    .issuerUri("https://nid.naver.com")
                    .authorizationUri("https://nid.naver.com/oauth2/authorize")
                    .tokenUri("https://nid.naver.com/oauth2/token")
                    .jwkSetUri("https://nid.naver.com/oauth2/jwks")
                    .userNameAttributeName("sub");
        } else {
            registration.scope("profile_nickname")
                    .authorizationUri("https://kauth.kakao.com/oauth/authorize")
                    .tokenUri("https://kauth.kakao.com/oauth/token")
                    .userInfoUri("https://kapi.kakao.com/v2/user/me")
                    .userNameAttributeName("id");
        }
        return java.util.Optional.of(registration.build());
    }

    private record Withdrawal(String id, MemberPrincipal principal, String provider, Instant expiresAt) {}
    private record Flow(String state, String next, Withdrawal withdrawal, Instant expiresAt) {}
    private record WithdrawalProof(MemberPrincipal principal, String provider, String subject,
                                   String accessToken, Instant tokenExpiry, Instant expiresAt) {}

    // The OAuth client itself is scoped to the callback. Withdrawal keeps a short-lived one-time proof.
    private static final class RequestAuthorizedClientRepository implements OAuth2AuthorizedClientRepository {
        @Override
        public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(
                String registrationId, Authentication principal, HttpServletRequest request) {
            return null;
        }

        @Override
        public void saveAuthorizedClient(OAuth2AuthorizedClient client, Authentication principal,
                                         HttpServletRequest request, HttpServletResponse response) {
            request.setAttribute(CLIENT, client);
        }

        @Override
        public void removeAuthorizedClient(String registrationId, Authentication principal,
                                           HttpServletRequest request, HttpServletResponse response) {
            request.removeAttribute(CLIENT);
        }
    }
}
