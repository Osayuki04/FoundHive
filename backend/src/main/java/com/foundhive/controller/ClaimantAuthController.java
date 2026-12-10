package com.foundhive.controller;

import com.foundhive.dto.CodeLoginRequest;
import com.foundhive.dto.EmailRequest;
import com.foundhive.dto.MessageResponse;
import com.foundhive.dto.TokenResponse;
import com.foundhive.service.ClaimantAuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lesson 11: logging in as a member of the public. Staying logged in and logging out use the same
 * {@code /api/v1/auth/refresh} and {@code /api/v1/auth/logout} as staff.
 */
@RestController
@RequestMapping("/api/v1/public")
public class ClaimantAuthController {

    private final ClaimantAuthService claimantAuth;

    public ClaimantAuthController(ClaimantAuthService claimantAuth) {
        this.claimantAuth = claimantAuth;
    }

    /** POST /api/v1/public/login-code {"email": "..."}: always 202 Accepted. */
    @PostMapping("/login-code")
    public ResponseEntity<MessageResponse> sendCode(@Valid @RequestBody EmailRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(claimantAuth.sendCode(request.email()));
    }

    /** POST /api/v1/public/login {"email": "...", "code": "123456"} */
    @PostMapping("/login")
    public TokenResponse logIn(@Valid @RequestBody CodeLoginRequest request) {
        return claimantAuth.logIn(request.email(), request.code());
    }
}
