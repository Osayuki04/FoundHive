package com.foundhive.dto;

import java.time.LocalDate;

import com.foundhive.model.ItemCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Lesson 11: "I lost..." Describe it the way you'd describe it to a friend. The more detail, the
 * better: staff will compare it with the item's private details if you claim it later (lesson 12).
 */
public record LostReportRequest(
        @NotNull(message = "Choose what kind of thing you lost")
        ItemCategory category,

        @NotBlank(message = "Describe what you lost")
        @Size(max = 1000, message = "Keep the description under 1000 characters")
        String description,

        @NotNull(message = "When did you lose it?")
        @PastOrPresent(message = "The date can't be in the future")
        LocalDate dateLost,

        @Size(max = 200, message = "Keep this under 200 characters")
        String whereLost) {
}
