package com.outpick.global.config;

import com.outpick.domain.member.security.AccessCookieAuthenticationFilter;
import com.outpick.domain.member.security.AuthTokenService;
import com.outpick.domain.member.security.SocialLogin;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    @Bean
    org.springframework.web.util.HttpSessionMutexListener socialSessionMutex() {
        return new org.springframework.web.util.HttpSessionMutexListener();
    }

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    SecurityFilterChain securityFilterChain(HttpSecurity http, AuthTokenService tokens,
                                           ObjectProvider<SocialLogin> socialLogin) throws Exception {
        var contexts = new RequestAttributeSecurityContextRepository();
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.csrfTokenRepository(new CookieCsrfTokenRepository()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityContext(security -> security.securityContextRepository(contexts))
                .addFilterAfter(new AccessCookieAuthenticationFilter(tokens, contexts), SecurityContextHolderFilter.class)
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.GET, "/ws").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/presence/ticket").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/signup").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/refresh", "/api/v1/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/password-reset/request", "/api/v1/auth/password-reset/validate", "/api/v1/auth/password-reset/confirm").permitAll()
                        .requestMatchers("/api/v1/auth/password-reset/validate").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/csrf", "/api/v1/auth/session",
                                SocialLogin.BASE + "/providers", SocialLogin.AUTHORIZE + "/*", SocialLogin.CALLBACK + "/*").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/places", "/api/v1/places/filters", "/api/v1/places/recommendations", "/api/v1/places/{placeId}").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/places/{placeId}/publication", "/api/v1/places/{placeId}/research-details", "/api/v1/places/{placeId}/verified-details", "/api/v1/places/{placeId}/snorkeling-safety", "/api/v1/places/{placeId}/fishery-protection").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/places/{placeId}/reviews").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/places/{placeId}/reports").hasRole("USER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/members/me/place-reports",
                                "/api/v1/members/me/place-reports/{reportId}").hasRole("USER")
                        .requestMatchers(HttpMethod.GET, "/api/v1/review-photos/{assetId}").permitAll()
                        .requestMatchers("/actuator/health", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint((request, response, error) ->
                        response.sendError(HttpStatus.UNAUTHORIZED.value())))
                .logout(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable);

        SocialLogin social = socialLogin.getIfAvailable();
        if (social != null) social.configure(http);
        return http.build();
    }
}
