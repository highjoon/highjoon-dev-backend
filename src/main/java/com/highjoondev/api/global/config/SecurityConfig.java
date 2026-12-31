package com.highjoondev.api.global.config;

import com.highjoondev.api.global.security.AdminAuthorizationManager;
import com.highjoondev.api.global.security.ApiAuthenticationErrorHandler;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(AdminAuthProperties.class)
@RequiredArgsConstructor
public class SecurityConfig {
    private static final String JWT_SET_URI = "https://www.googleapis.com/oauth2/v3/certs";
    private static final List<String> ISSUERS = List.of("https://accounts.google.com", "accounts.google.com");
    private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    private final AdminAuthorizationManager adminAuthorizationManager;
    private final ApiAuthenticationErrorHandler errorHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(this::authorize)
                .oauth2ResourceServer(
                        oauth2 -> oauth2.jwt(Customizer.withDefaults()).authenticationEntryPoint(errorHandler))
                .exceptionHandling(exception ->
                        exception.authenticationEntryPoint(errorHandler).accessDeniedHandler(errorHandler))
                .build();
    }

    private void authorize(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        auth.requestMatchers(request -> request.getParameter("includeHidden") != null)
                .access(adminAuthorizationManager)
                .requestMatchers(HttpMethod.POST, "/api/v1/posts/*/views")
                .permitAll()
                .requestMatchers("/api/v1/drafts/**", "/api/v1/post-views/**")
                .access(adminAuthorizationManager)
                .requestMatchers(request -> READ_METHODS.contains(request.getMethod()))
                .permitAll()
                .anyRequest()
                .access(adminAuthorizationManager);
    }

    @Bean
    public JwtDecoder jwtDecoder(AdminAuthProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(JWT_SET_URI).build();
        decoder.setJwtValidator(googleTokenValidator(properties));

        return decoder;
    }

    public static OAuth2TokenValidator<Jwt> googleTokenValidator(AdminAuthProperties properties) {
        return new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                new JwtClaimValidator<Object>(
                        JwtClaimNames.ISS, issuer -> issuer != null && ISSUERS.contains(issuer.toString())),
                new JwtClaimValidator<List<String>>(
                        JwtClaimNames.AUD,
                        audience -> audience != null && audience.contains(properties.googleClientId())));
    }
}
