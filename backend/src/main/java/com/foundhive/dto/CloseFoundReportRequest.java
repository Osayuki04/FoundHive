package com.foundhive.dto;

import com.foundhive.model.FoundReportStatus;
import jakarta.validation.constraints.NotNull;

/** Staff are done with a found report: LOGGED (it's in the box now) or DISMISSED. */
public record CloseFoundReportRequest(
        @NotNull(message = "Choose LOGGED or DISMISSED")
        FoundReportStatus outcome) {
}
