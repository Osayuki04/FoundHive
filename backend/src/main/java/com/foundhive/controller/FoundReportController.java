package com.foundhive.controller;

import com.foundhive.dto.FoundReportRequest;
import com.foundhive.dto.FoundReportResponse;
import com.foundhive.service.FoundReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** "I found something here", for members of the public. Needs a claimant's login, like lost reports. */
@RestController
@RequestMapping("/api/v1/public")
@PreAuthorize("hasRole('CLAIMANT')")
public class FoundReportController {

    private final FoundReportService foundReports;

    public FoundReportController(FoundReportService foundReports) {
        this.foundReports = foundReports;
    }

    /** POST /api/v1/public/boxes/{code}/found-reports */
    @PostMapping("/boxes/{code}/found-reports")
    @ResponseStatus(HttpStatus.CREATED)
    public FoundReportResponse file(@Valid @RequestBody FoundReportRequest request) {
        return foundReports.file(request);
    }
}
