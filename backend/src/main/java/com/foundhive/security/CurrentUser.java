package com.foundhive.security;

import java.util.Optional;
import java.util.UUID;

import com.foundhive.exception.ForbiddenException;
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

    /**
     * The institution from the token, or empty if nobody is logged in, or if it's a claimant's token
     * (lesson 11), which has no institution.
     */
    public Optional<UUID> institutionIdIfLoggedIn() {
        return jwt().map(jwt -> jwt.getClaimAsString(AccessTokenIssuer.INSTITUTION_CLAIM)).map(UUID::fromString);
    }

    /**
     * Lesson 11: the logged-in member of the public. Throws 401 if nobody is logged in, and 403 if it's
     * a member of staff (staff file reports and claims with a personal account, like everyone else).
     */
    public UUID claimantId() {
        Jwt jwt = token();
        if (!AccessTokenIssuer.CLAIMANT_ROLE.equals(jwt.getClaimAsString(AccessTokenIssuer.ROLE_CLAIM))) {
            throw new ForbiddenException("Log in with your email code to do this.");
        }
        return UUID.fromString(jwt.getSubject());
    }

    /** Lesson 18: "OWNER", "STAFF" or "CLAIMANT". */
    public String role() {
        return token().getClaimAsString(AccessTokenIssuer.ROLE_CLAIM);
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
