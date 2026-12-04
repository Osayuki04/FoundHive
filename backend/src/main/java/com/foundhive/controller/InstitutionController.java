package com.foundhive.controller;

import java.net.URI;

import com.foundhive.dto.CreateInstitutionRequest;
import com.foundhive.dto.InstitutionResponse;
import com.foundhive.service.InstitutionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Warning: for now anyone can create an institution. Lessons 5 and 6 add sign-up and login.
 */
@RestController
@RequestMapping("/api/v1/institutions")
public class InstitutionController {

    private final InstitutionService institutionService;

    public InstitutionController(InstitutionService institutionService) {
        this.institutionService = institutionService;
    }

    @PostMapping
    public ResponseEntity<InstitutionResponse> create(@Valid @RequestBody CreateInstitutionRequest request) {
        InstitutionResponse created = institutionService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{slug}").buildAndExpand(created.slug()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{slug}")
    public InstitutionResponse get(@PathVariable String slug) {
        return institutionService.getBySlug(slug);
    }
}
