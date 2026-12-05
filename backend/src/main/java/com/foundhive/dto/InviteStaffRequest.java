package com.foundhive.dto;

import com.foundhive.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InviteStaffRequest(
        @NotBlank(message = "Enter their email address")
        @Email(message = "That doesn't look like an email address")
        @Size(max = 254, message = "Email must be 254 characters or fewer")
        String email,

        @NotNull(message = "Choose a role: OWNER or STAFF")
        Role role) {
}
