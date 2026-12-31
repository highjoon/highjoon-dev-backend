package com.highjoondev.api.global.security;

import com.highjoondev.api.global.config.AdminAuthProperties;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminAuthorizationManager implements AuthorizationManager<RequestAuthorizationContext> {
    private final AdminAuthProperties properties;

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authentication, RequestAuthorizationContext context) {
        boolean granted = authentication.get() instanceof JwtAuthenticationToken token && isAdmin(token.getToken());

        return new AuthorizationDecision(granted);
    }

    private boolean isAdmin(Jwt jwt) {
        return !properties.email().isBlank()
                && properties.email().equals(jwt.getClaimAsString("email"))
                && Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"));
    }
}
