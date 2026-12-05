package com.foundhive.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * What someone sends to add a collection desk.
 */
public record CreateDeskRequest(
        @NotBlank(message = "Give the desk a name")
        @Size(max = 80, message = "Name must be 80 characters or fewer")
        String name,

        @Size(max = 120, message = "Opening hours must be 120 characters or fewer")
        String openingHours) {
}
