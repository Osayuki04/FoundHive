package com.foundhive.controller;

import java.util.List;
import java.util.UUID;

import com.foundhive.dto.LostReportRequest;
import com.foundhive.dto.LostReportResponse;
import com.foundhive.service.LostReportService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lesson 11: lost reports, for members of the public. Every address here needs a claimant's login
 * ({@code hasRole('CLAIMANT')}); a staff token gets 403.
 */
@RestController
@RequestMapping("/api/v1/public")
@PreAuthorize("hasRole('CLAIMANT')")
public class LostReportController {

    private final LostReportService lostReports;

    public LostReportController(LostReportService lostReports) {
        this.lostReports = lostReports;
    }

    /** POST /api/v1/public/boxes/{code}/lost-reports: "I lost something here." */
    @PostMapping("/boxes/{code}/lost-reports")
    @ResponseStatus(HttpStatus.CREATED)
    public LostReportResponse file(@Valid @RequestBody LostReportRequest request) {
        return lostReports.file(request);
    }

    /** GET /api/v1/public/me/lost-reports */
    @GetMapping("/me/lost-reports")
    public List<LostReportResponse> mine() {
        return lostReports.mine();
    }

    /** POST /api/v1/public/me/lost-reports/{id}/close */
    @PostMapping("/me/lost-reports/{id}/close")
    public LostReportResponse close(@PathVariable UUID id) {
        return lostReports.close(id);
    }
}
