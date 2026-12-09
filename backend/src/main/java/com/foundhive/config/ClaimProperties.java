package com.foundhive.config;

import java.time.Duration;

import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Lesson 12: settings under {@code foundhive.claims}.
 *
 * @param pickupTime  how long someone has to collect an item after their claim is approved (7 days)
 * @param forgetAfter how long after a claim ends we delete their name, phone and answers (90 days)
 */
@Validated
@ConfigurationProperties(prefix = "foundhive.claims")
public record ClaimProperties(@NotNull Duration pickupTime, @NotNull Duration forgetAfter) {
}
