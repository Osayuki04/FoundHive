package com.foundhive.controller;

import com.foundhive.dto.AuditEventResponse;
import com.foundhive.dto.PageResponse;
import com.foundhive.service.AuditService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET .../audit: who did what, newest first. Owners only.
 */
@RestController
@RequestMapping("/api/v1/institutions/{slug}/audit")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasRole('OWNER')")
    public PageResponse<AuditEventResponse> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
        return auditService.list(page, size);
    }
}
