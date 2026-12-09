package com.foundhive.controller;

import com.foundhive.dto.PageResponse;
import com.foundhive.dto.PublicInstitutionResponse;
import com.foundhive.service.InstitutionDirectoryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/v1/public/institutions?q=library&page=0: the directory the app shows when someone has no
 * QR code to scan. No login needed, like the public box itself.
 */
@RestController
public class PublicInstitutionController {

    private final InstitutionDirectoryService directory;

    public PublicInstitutionController(InstitutionDirectoryService directory) {
        this.directory = directory;
    }

    @GetMapping("/api/v1/public/institutions")
    public PageResponse<PublicInstitutionResponse> search(
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return directory.search(q, page, size);
    }
}
