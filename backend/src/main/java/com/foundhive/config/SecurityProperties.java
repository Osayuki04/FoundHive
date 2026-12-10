package com.foundhive.config;

import java.time.Duration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Settings under {@code foundhive.security} in application.yml.
 *
 * <p>{@code @Validated} makes the app refuse to start if a rule is broken. A missing or short secret
 * stops the app straight away with a clear message, instead of failing later in a confusing way.
 *
 * @param jwtSecret                 the key that signs login tokens (from FOUNDHIVE_JWT_SECRET in .env)
 * @param accessTokenLifetime       how long an access token works (15 minutes)
 * @param refreshTokenLifetime      how long a refresh token works (30 days)
 * @param emailLinkLifetime         how long a "confirm your email" link works (24 hours)
 * @param invitationLifetime        how long a staff invitation works (7 days)
 * @param loginCodeLifetime         lesson 11: how long an emailed login code works (10 minutes)
 */
@Validated
@ConfigurationProperties(prefix = "foundhive.security")
public record SecurityProperties(
        @NotBlank(message = "Set FOUNDHIVE_JWT_SECRET in your .env file (lesson 6)")
        @Size(min = 32, message = "FOUNDHIVE_JWT_SECRET must be at least 32 characters long")
        String jwtSecret,
        @NotNull Duration accessTokenLifetime,
        @NotNull Duration refreshTokenLifetime,
        @NotNull Duration emailLinkLifetime,
        @NotNull Duration invitationLifetime,
        @NotNull Duration loginCodeLifetime) {
}
