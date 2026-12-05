package com.foundhive.dto;

/**
 * The answer to a sign-up. Notice there's no token: you can't log in until your email is confirmed.
 */
public record SignupResponse(InstitutionResponse institution, String email, String message) {
}
