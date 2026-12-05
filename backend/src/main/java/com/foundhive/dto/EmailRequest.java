package com.foundhive.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Just an email address, for "send me a new link".
 */
public record EmailRequest(
        @NotBlank(message = "Enter your email address")
        @Email(message = "That doesn't look like an email address")
        String email) {
}
