package com.foundhive.dto;

import com.foundhive.model.InstitutionKind;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** The website's "Join the waitlist" form. */
public record WaitlistRequest(
        @NotBlank(message = "Tell us your name")
        @Size(max = 100, message = "Use 100 characters or fewer")
        String name,

        @NotBlank(message = "Enter your work email")
        @Email(message = "That doesn't look like an email address")
        @Size(max = 254, message = "Use 254 characters or fewer")
        String email,

        @NotBlank(message = "Tell us where you work")
        @Size(max = 150, message = "Use 150 characters or fewer")
        String institutionName,

        @NotNull(message = "Choose what sort of place it is")
        InstitutionKind institutionKind) {
}
