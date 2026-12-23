package com.foundhive.controller;

import com.foundhive.dto.EmailRequest;
import com.foundhive.dto.LoginRequest;
import com.foundhive.dto.MeResponse;
import com.foundhive.dto.MessageResponse;
import com.foundhive.dto.RefreshRequest;
import com.foundhive.dto.SupabaseSignInRequest;
import com.foundhive.dto.TokenResponse;
import com.foundhive.security.CurrentUser;
import com.foundhive.service.AuthService;
import com.foundhive.service.EmailVerificationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Everything about proving who you are: confirming your email (lesson 5), and logging in, staying
 * logged in and logging out (lesson 6).
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final EmailVerificationService emailVerification;
    private final AuthService authService;
    private final CurrentUser currentUser;

    public AuthController(EmailVerificationService emailVerification, AuthService authService,
            CurrentUser currentUser) {
        this.emailVerification = emailVerification;
        this.authService = authService;
        this.currentUser = currentUser;
    }

    /** The link in the "confirm your email" message points here. */
    @GetMapping("/verify-email")
    public MessageResponse verifyEmail(@RequestParam String token) {
        return emailVerification.verify(token);
    }

    /** "Send me a new link." Always 202, whether or not the email has an account. */
    @PostMapping("/resend-verification")
    public ResponseEntity<MessageResponse> resendVerification(@Valid @RequestBody EmailRequest request) {
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(emailVerification.resend(request.email()));
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request.email(), request.password());
    }

    /** Signing in with Google or Microsoft, through Supabase. */
    @PostMapping("/supabase")
    public TokenResponse supabase(@Valid @RequestBody SupabaseSignInRequest request) {
        return authService.signInWithSupabase(request.accessToken(), request.as());
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    /** Always 204 No Content, even for an unknown token: there's nothing useful to tell the caller. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    /** "Who am I?" Needs an access token. */
    @GetMapping("/me")
    public MeResponse me() {
        return authService.me(currentUser.id());
    }
}
