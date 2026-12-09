package com.foundhive.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.foundhive.model.ItemCategory;
import com.foundhive.model.LostReport;
import com.foundhive.model.LostReportStatus;

/**
 * Lesson 11: a lost report, as the person who wrote it sees it.
 *
 * @param possibleMatches items already in the box that look like it (only when it's just been filed)
 */
public record LostReportResponse(
        UUID id,
        ItemCategory category,
        String description,
        LocalDate dateLost,
        String whereLost,
        LostReportStatus status,
        Instant createdAt,
        List<PublicItemResponse> possibleMatches) {

    public static LostReportResponse from(LostReport report, List<PublicItemResponse> possibleMatches) {
        return new LostReportResponse(report.getId(), report.getCategory(), report.getDescription(),
                report.getDateLost(), report.getWhereLost(), report.getStatus(), report.getCreatedAt(),
                possibleMatches);
    }
}
