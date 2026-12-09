package com.foundhive.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Lesson 11: the email address and the 6-digit code we sent to it. */
public record CodeLoginRequest(
        @NotBlank(message = "Enter your email address")
        @Email(message = "That doesn't look like an email address")
        String email,

        @NotBlank(message = "Enter the code from the email")
        @Pattern(regexp = "\\d{6}", message = "The code is 6 digits")
        String code) {

    @Override
    public String toString() {
        return "CodeLoginRequest[email=" + email + "]";
    }
}
