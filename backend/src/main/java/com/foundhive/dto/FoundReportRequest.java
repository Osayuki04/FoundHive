package com.foundhive.dto;

import java.time.LocalDate;

import com.foundhive.model.ItemCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * "I found something here."
 *
 * @param handedIn true if they already gave it to staff, false if they still have it
 */
public record FoundReportRequest(
        @NotNull(message = "Choose what kind of thing you found")
        ItemCategory category,

        @NotBlank(message = "Describe what you found")
        @Size(max = 1000, message = "Keep the description under 1000 characters")
        String description,

        @NotNull(message = "When did you find it?")
        @PastOrPresent(message = "The date can't be in the future")
        LocalDate dateFound,

        @Size(max = 200, message = "Keep this under 200 characters")
        String whereFound,

        @NotNull(message = "Say whether you've handed it in")
        Boolean handedIn) {
}
