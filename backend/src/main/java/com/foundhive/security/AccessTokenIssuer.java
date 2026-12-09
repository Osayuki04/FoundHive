package com.foundhive.security;

import java.time.Clock;
import java.time.Instant;

import com.foundhive.config.SecurityProperties;
import com.foundhive.model.AppUser;
import com.foundhive.model.Claimant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/**
 * Makes the short-lived access token: a signed note that says who you are, which institution you
 * belong to, and your role.
 */
@Component
public class AccessTokenIssuer {

    public static final String INSTITUTION_CLAIM = "inst";
    public static final String ROLE_CLAIM = "role";

    /** Lesson 11: the role written in a member of the public's token. They have no institution. */
    public static final String CLAIMANT_ROLE = "CLAIMANT";

    private final JwtEncoder encoder;
    private final SecurityProperties properties;
    private final Clock clock;

    public AccessTokenIssuer(JwtEncoder encoder, SecurityProperties properties, Clock clock) {
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    public String issueFor(AppUser user) {
        Instant now = Instant.now(clock);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(properties.accessTokenLifetime()))
                .claim(INSTITUTION_CLAIM, user.getInstitutionId().toString())
                .claim(ROLE_CLAIM, user.getRole().name())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /**
     * Lesson 11: a token for a member of the public. Same shape as staff tokens, but the role is
     * CLAIMANT and there's no "inst" claim, so {@code TenantInterceptor} will never let it into a
     * staff address.
     */
    public String issueForClaimant(Claimant claimant) {
        Instant now = Instant.now(clock);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .subject(claimant.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(properties.accessTokenLifetime()))
                .claim(ROLE_CLAIM, CLAIMANT_ROLE)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long lifetimeSeconds() {
        return properties.accessTokenLifetime().toSeconds();
    }
}
