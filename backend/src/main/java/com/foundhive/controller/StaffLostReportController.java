package com.foundhive.controller;

import com.foundhive.dto.PageResponse;
import com.foundhive.dto.StaffLostReportResponse;
import com.foundhive.service.LostReportService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Lesson 11: staff read the lost reports filed at their institution. */
@RestController
@RequestMapping("/api/v1/institutions/{slug}/lost-reports")
public class StaffLostReportController {

    private final LostReportService lostReports;

    public StaffLostReportController(LostReportService lostReports) {
        this.lostReports = lostReports;
    }

    @GetMapping
    public PageResponse<StaffLostReportResponse> open(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return lostReports.openForStaff(page, size);
    }
}
