package com.foundhive.controller;

import com.foundhive.dto.InstitutionResponse;
import com.foundhive.dto.RenameInstitutionRequest;
import com.foundhive.service.InstitutionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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

    /**
     * Lesson 10: GET .../qr.png?size=600 answers with a picture, not JSON. {@code produces} sets the
     * Content-Type header to image/png so browsers show it.
     */
    @GetMapping(path = "/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] qrCode(@RequestParam(defaultValue = "600") @Min(100) @Max(2000) int size) {
        return institutionService.qrCode(size);
    }

    /** Lesson 10: GET .../poster.png, an A4 poster to print. */
    @GetMapping(path = "/poster.png", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] poster() {
        return institutionService.poster();
    }

    /** Lesson 10: POST .../public-code makes a new QR code. Owners only. */
    @PostMapping("/public-code")
    @PreAuthorize("hasRole('OWNER')")
    public InstitutionResponse changePublicCode() {
        return institutionService.changePublicCode();
    }
}
