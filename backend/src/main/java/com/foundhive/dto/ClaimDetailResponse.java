package com.foundhive.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.foundhive.model.ClaimStatus;

/**
 * Lesson 12: everything staff need to decide, on one screen.
 *
 * <p>Left: what the claimant said. Right: the item, <b>with</b> its private details. Below: the
 * evidence we can add ourselves.
 *
 * @param item                  the item, as staff see it (private details included)
 * @param otherOpenClaims       how many other people are claiming the same item
 * @param reportsBeforeItWasFound this person's lost reports here, written before the item was handed in:
 *                              strong evidence, because nobody can describe an item before it exists in the box
 * @param earlierRejections     how many of this person's claims here were rejected before
 */
public record ClaimDetailResponse(
        UUID id,
        long version,
        ClaimStatus status,
        String claimantEmail,
        String fullName,
        String phone,
        String description,
        LocalDate dateLost,
        String whereLost,
        Instant createdAt,
        ItemResponse item,
        int otherOpenClaims,
        List<StaffLostReportResponse> reportsBeforeItWasFound,
        long earlierRejections,
        String decisionReason,
        Instant pickupBy,
        Instant collectedAt) {
}
