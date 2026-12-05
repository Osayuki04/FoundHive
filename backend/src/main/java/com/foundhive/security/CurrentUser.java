package com.foundhive.security;

import java.util.Optional;
import java.util.UUID;

import com.foundhive.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Answers "who is making this request?" from the access token Spring Security already checked.
 *
 * <p>Spring Security keeps the logged-in person in the {@code SecurityContextHolder}: another name
 * badge, like {@code TenantContext}, that lives only as long as the request.
 */
@Component
public class CurrentUser {

    /** The logged-in person's id. Throws 401 if nobody is logged in. */
    public UUID id() {
        return UUID.fromString(token().getSubject());
    }

    /** The institution written inside the token. Throws 401 if nobody is logged in. */
    public UUID institutionId() {
        return UUID.fromString(token().getClaimAsString(AccessTokenIssuer.INSTITUTION_CLAIM));
    }

    /** The institution from the token, or empty if nobody is logged in. */
    public Optional<UUID> institutionIdIfLoggedIn() {
        return jwt().map(jwt -> UUID.fromString(jwt.getClaimAsString(AccessTokenIssuer.INSTITUTION_CLAIM)));
    }

    private Jwt token() {
        return jwt().orElseThrow(() -> new UnauthorizedException("Log in first."));
    }

    private static Optional<Jwt> jwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            return Optional.of(jwtAuthentication.getToken());
        }
        return Optional.empty();
    }
}
