package com.foundhive.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.foundhive.model.FoundReport;
import com.foundhive.model.FoundReportStatus;
import com.foundhive.model.ItemCategory;

/**
 * A "found something" report. Staff get the finder's email too ({@code email}); the finder's own
 * copy leaves it out.
 */
public record FoundReportResponse(
        UUID id,
        ItemCategory category,
        String description,
        LocalDate dateFound,
        String whereFound,
        boolean handedIn,
        FoundReportStatus status,
        Instant createdAt,
        String email,
        long version) {

    public static FoundReportResponse from(FoundReport report, String email) {
        return new FoundReportResponse(report.getId(), report.getCategory(), report.getDescription(),
                report.getDateFound(), report.getWhereFound(), report.isHandedIn(), report.getStatus(),
                report.getCreatedAt(), email, report.getVersion());
    }
}
