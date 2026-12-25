package com.foundhive.controller;

import java.util.UUID;

import com.foundhive.dto.CloseFoundReportRequest;
import com.foundhive.dto.FoundReportResponse;
import com.foundhive.dto.PageResponse;
import com.foundhive.model.FoundReportStatus;
import com.foundhive.service.FoundReportService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Staff read the "found something" reports filed at their institution, and close them. */
@RestController
@RequestMapping("/api/v1/institutions/{slug}/found-reports")
public class StaffFoundReportController {

    private final FoundReportService foundReports;

    public StaffFoundReportController(FoundReportService foundReports) {
        this.foundReports = foundReports;
    }

    @GetMapping
    public PageResponse<FoundReportResponse> list(
            @RequestParam(defaultValue = "OPEN") FoundReportStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return foundReports.forStaff(status, page, size);
    }

    /** POST .../found-reports/{id}/close with {"outcome": "LOGGED"} or {"outcome": "DISMISSED"} */
    @PostMapping("/{id}/close")
    public FoundReportResponse close(@PathVariable UUID id, @Valid @RequestBody CloseFoundReportRequest request) {
        return foundReports.close(id, request);
    }
}
