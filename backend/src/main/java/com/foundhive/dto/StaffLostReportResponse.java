package com.foundhive.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.foundhive.model.ItemCategory;
import com.foundhive.model.LostReport;
import com.foundhive.model.LostReportStatus;

/** Lesson 11: a lost report, as staff see it: with the person's email so they can get in touch. */
public record StaffLostReportResponse(
        UUID id,
        String email,
        ItemCategory category,
        String description,
        LocalDate dateLost,
        String whereLost,
        LostReportStatus status,
        Instant createdAt) {

    public static StaffLostReportResponse from(LostReport report, String email) {
        return new StaffLostReportResponse(report.getId(), email, report.getCategory(), report.getDescription(),
                report.getDateLost(), report.getWhereLost(), report.getStatus(), report.getCreatedAt());
    }
}
