package com.outpick.domain.member.security;

import java.time.Duration;
import java.net.http.HttpClient;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

@Component
public class ProviderRevocation {
    private final Environment env;
    private final RestClient api;

    @org.springframework.beans.factory.annotation.Autowired
    public ProviderRevocation(Environment env) {
        this(env, client());
    }

    ProviderRevocation(Environment env, RestClient api) {
        this.env = env;
        this.api = api;
    }

    private static RestClient client() {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(4)).build());
        factory.setReadTimeout(Duration.ofSeconds(4));
        return RestClient.builder().requestFactory(factory).build();
    }

    public boolean revoke(String provider, String subject, String token) {
        if ("kakao".equals(provider)) {
            var result = api.post().uri("https://kapi.kakao.com/v1/user/unlink")
                    .headers(h -> h.setBearerAuth(token)).retrieve().toEntity(JsonNode.class);
            var body = result.getBody();
            return result.getStatusCode().value() == 200 && body != null
                    && body.path("id").isIntegralNumber() && subject.equals(body.path("id").asText());
        }
        var form = new LinkedMultiValueMap<String, String>();
        form.add("token", token);
        String url = switch (provider) {
            case "google" -> "https://oauth2.googleapis.com/revoke";
            case "naver" -> {
                form.add("client_id", env.getRequiredProperty("NAVER_CLIENT_ID"));
                form.add("client_secret", env.getRequiredProperty("NAVER_CLIENT_SECRET"));
                form.add("token_type_hint", "access_token");
                yield "https://nid.naver.com/oauth2/revoke";
            }
            default -> throw new IllegalArgumentException("Unknown provider");
        };
        var result = api.post().uri(url).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form).retrieve().toEntity(String.class);
        // RFC 7009 acknowledges an already invalid token with HTTP 200 as well.
        return result.getStatusCode().value() == 200 && (result.getBody() == null
                || result.getBody().isBlank() || ("google".equals(provider) && "{}".equals(result.getBody().strip())));
    }
}
