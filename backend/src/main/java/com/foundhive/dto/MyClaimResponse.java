package com.foundhive.dto;

import java.time.Instant;
import java.util.UUID;

import com.foundhive.model.ClaimStatus;

/**
 * Lesson 12: one of my claims, as the claimant sees it.
 *
 * @param boxCode the box it's in: the app uses it to build {@code /public/boxes/{boxCode}/claims/{id}/...}
 */
public record MyClaimResponse(
        UUID id,
        String institutionName,
        String boxCode,
        String itemName,
        ClaimStatus status,
        String decisionReason,
        Instant pickupBy,
        Instant createdAt) {
}
