package com.foundhive.event;

import java.time.Instant;

/**
 * Lesson 12: tell the claimant what staff decided.
 *
 * @param pickupBy when approved: the last moment to collect it; otherwise null
 * @param reason   when rejected: why
 */
public record ClaimDecided(String email, String institutionName, String itemName, boolean approved,
        Instant pickupBy, String reason) {
}
