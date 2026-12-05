package com.foundhive.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * What someone sends to sign their institution up: the institution, and the owner's own account.
 *
 * @param institutionName the full name, e.g. "University of Wolverhampton Library"
 * @param slug            the short name for web addresses, e.g. "wlv-library"
 * @param yourName        the owner's name, shown to their staff
 * @param email           the owner's email. We send a link here to check it's really theirs.
 * @param password        at least 12 characters. Stored only as a BCrypt hash.
 */
public record SignupRequest(
        @NotBlank(message = "Give the institution a name")
        @Size(max = 120, message = "Name must be 120 characters or fewer")
        String institutionName,

        @NotBlank(message = "Choose a short name for web addresses")
        @Size(min = 3, max = 60, message = "Short name must be 3 to 60 characters")
        @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*",
                message = "Use lowercase letters, numbers and single dashes, like wlv-library")
        String slug,

        @NotBlank(message = "Tell us your name")
        @Size(max = 80, message = "Your name must be 80 characters or fewer")
        String yourName,

        @NotBlank(message = "Enter your email address")
        @Email(message = "That doesn't look like an email address")
        @Size(max = 254, message = "Email must be 254 characters or fewer")
        String email,

        @NotBlank(message = "Choose a password")
        @Size(min = 12, max = 64, message = "Password must be 12 to 64 characters")
        String password) {

    /** Records print every field. Never print the password, even by accident in a log. */
    @Override
    public String toString() {
        return "SignupRequest[slug=" + slug + ", email=" + email + "]";
    }
}
