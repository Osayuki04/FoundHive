package com.foundhive.dto;

import java.time.Instant;
import java.util.UUID;

import com.foundhive.model.ClaimStatus;

/**
 * Lesson 12: one line in the staff's list of claims.
 *
 * @param contested true if two or more people are claiming the same item right now
 */
public record ClaimSummaryResponse(
        UUID id,
        UUID itemId,
        String itemName,
        String claimantEmail,
        String fullName,
        ClaimStatus status,
        boolean contested,
        Instant createdAt,
        long version) {
}
