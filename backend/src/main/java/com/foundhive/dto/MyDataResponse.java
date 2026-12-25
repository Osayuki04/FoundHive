package com.foundhive.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.foundhive.model.ClaimStatus;

/**
 * Lesson 21: "everything you know about me" (UK GDPR, the right of access). Everything we hold about a
 * member of the public, in one answer they can save.
 */
public record MyDataResponse(
        String email,
        Instant accountCreatedAt,
        Instant lastLoginAt,
        List<ClaimData> claims,
        List<LostReportResponse> lostReports,
        List<FoundReportResponse> foundReports,
        int phonesRegisteredForNotifications) {

    /** A claim, including the answers they gave (which the normal claim list doesn't show). */
    public record ClaimData(
            UUID id,
            String institutionName,
            String itemName,
            ClaimStatus status,
            String fullName,
            String phone,
            String description,
            LocalDate dateLost,
            String whereLost,
            String decisionReason,
            Instant createdAt,
            Instant pickupBy,
            Instant collectedAt,
            Instant answersDeletedAt) {
    }
}
