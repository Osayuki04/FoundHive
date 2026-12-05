package com.foundhive.controller;

import com.foundhive.dto.InstitutionResponse;
import com.foundhive.dto.RenameInstitutionRequest;
import com.foundhive.service.InstitutionService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Your own institution. New institutions are made by signing up ({@link SignupController}).
 */
@RestController
@RequestMapping("/api/v1/institutions/{slug}")
public class InstitutionController {

    private final InstitutionService institutionService;

    public InstitutionController(InstitutionService institutionService) {
        this.institutionService = institutionService;
    }

    @GetMapping
    public InstitutionResponse get() {
        return institutionService.getCurrent();
    }

    /** Only owners can rename. Staff get 403: they know the institution exists, they just can't do this. */
    @PatchMapping
    @PreAuthorize("hasRole('OWNER')")
    public InstitutionResponse rename(@Valid @RequestBody RenameInstitutionRequest request) {
        return institutionService.rename(request.name());
    }
}
