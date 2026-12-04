package com.foundhive.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * What someone sends to create an institution.
 *
 * @param name the full name, e.g. "University of Wolverhampton Library"
 * @param slug the short name for web addresses, e.g. "wlv-library": lowercase letters, numbers and dashes
 */
public record CreateInstitutionRequest(
        @NotBlank(message = "Give the institution a name")
        @Size(max = 120, message = "Name must be 120 characters or fewer")
        String name,

        @NotBlank(message = "Choose a short name for web addresses")
        @Size(min = 3, max = 60, message = "Short name must be 3 to 60 characters")
        @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*",
                message = "Use lowercase letters, numbers and single dashes, like wlv-library")
        String slug) {
}
