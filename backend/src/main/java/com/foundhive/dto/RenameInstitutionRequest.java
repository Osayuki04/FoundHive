package com.foundhive.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RenameInstitutionRequest(
        @NotBlank(message = "Give the institution a name")
        @Size(max = 120, message = "Name must be 120 characters or fewer")
        String name) {
}
