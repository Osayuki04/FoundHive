package com.foundhive.controller;

import java.net.URI;

import com.foundhive.dto.SignupRequest;
import com.foundhive.dto.SignupResponse;
import com.foundhive.service.SignupService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * POST /api/v1/signup: the only way to make a new institution. Open to everyone.
 */
@RestController
public class SignupController {

    private final SignupService signupService;

    public SignupController(SignupService signupService) {
        this.signupService = signupService;
    }

    @PostMapping("/api/v1/signup")
    public ResponseEntity<SignupResponse> signUp(@Valid @RequestBody SignupRequest request) {
        SignupResponse created = signupService.signUp(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/institutions/{slug}").buildAndExpand(created.institution().slug()).toUri();
        return ResponseEntity.created(location).body(created);
    }
}
