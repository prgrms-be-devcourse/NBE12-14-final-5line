package com.outpick.domain.member.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.client.authentication.OAuth2LoginAuthenticationToken;
import org.springframework.security.oauth2.client.oidc.authentication.OidcAuthorizationCodeAuthenticationProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.endpoint.*;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SocialOidcValidationTests {
    @Test
    void registeredOidcProvidersValidateEveryIdTokenBeforeSignIn() throws Exception {
        var signing = new RSAKeyGenerator(2048).keyID("fixture").generate();
        var other = new RSAKeyGenerator(2048).keyID("fixture").generate();
        String nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(
                MessageDigest.getInstance("SHA-256").digest("test-nonce".getBytes(StandardCharsets.US_ASCII)));
        var keys = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        keys.createContext("/keys", exchange -> {
            byte[] json = new com.nimbusds.jose.jwk.JWKSet(signing.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, json.length);
            try (var output = exchange.getResponseBody()) { output.write(json); }
        });
        keys.start();
        try {
            for (String issuer : new String[]{"https://accounts.google.com", "https://nid.naver.com"}) {
                var client = ClientRegistration.withRegistrationId("fixture").clientId("client").clientSecret("fixture")
                        .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE).scope("openid")
                        .issuerUri(issuer).authorizationUri(issuer + "/authorize").tokenUri(issuer + "/token")
                        .jwkSetUri("http://127.0.0.1:" + keys.getAddress().getPort() + "/keys")
                        .redirectUri("http://localhost/callback").build();
                for (String changed : new String[]{"valid", "issuer", "audience", "nonce", "signature", "expiry"}) {
                    Instant now = Instant.now();
                    var claims = new JWTClaimsSet.Builder().subject("fixture-subject")
                            .issuer(changed.equals("issuer") ? "https://other.invalid" : issuer)
                            .audience(changed.equals("audience") ? "other-client" : "client")
                            .issueTime(Date.from(now.minusSeconds(600)))
                            .expirationTime(Date.from(now.plusSeconds(changed.equals("expiry") ? -300 : 300)))
                            .claim("nonce", changed.equals("nonce") ? "other-nonce" : nonce).build();
                    var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("fixture").build(), claims);
                    jwt.sign(new RSASSASigner(changed.equals("signature") ? other : signing));
                    var validator = new OidcAuthorizationCodeAuthenticationProvider(request ->
                            OAuth2AccessTokenResponse.withToken("test-access").tokenType(OAuth2AccessToken.TokenType.BEARER)
                                    .expiresIn(300).additionalParameters(java.util.Map.of("id_token", jwt.serialize())).build(),
                            request -> new DefaultOidcUser(Set.of(), request.getIdToken()));
                    var auth = OAuth2AuthorizationRequest.authorizationCode().clientId("client").scope("openid")
                            .authorizationUri(issuer + "/authorize").redirectUri(client.getRedirectUri()).state("test-state")
                            .attributes(values -> values.put("nonce", "test-nonce")).build();
                    var response = OAuth2AuthorizationResponse.success("test-code").state("test-state")
                            .redirectUri(client.getRedirectUri()).build();
                    var login = new OAuth2LoginAuthenticationToken(client, new OAuth2AuthorizationExchange(auth, response));
                    if (changed.equals("valid")) {
                        assertThat(validator.authenticate(login).isAuthenticated()).isTrue();
                    } else {
                        assertThatThrownBy(() -> validator.authenticate(login)).as("%s %s", issuer, changed)
                                .isInstanceOf(OAuth2AuthenticationException.class);
                    }
                }
            }
        } finally {
            keys.stop(0);
        }
    }
}
