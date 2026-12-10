package com.foundhive.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

/**
 * Lesson 12: "This is mine, and here's how I know."
 *
 * <p>The description is the proof. The app asks open questions ("Describe it. Anything inside it?
 * Any marks or damage?") and never shows the item's private details, so only the real owner can
 * answer well.
 */
public record ClaimRequest(
        @NotBlank(message = "Enter your full name, as on your photo ID")
        @Size(max = 120, message = "Keep your name under 120 characters")
        String fullName,

        @Size(max = 40, message = "Keep the phone number under 40 characters")
        String phone,

        @NotBlank(message = "Describe the item so staff can tell it's yours")
        @Size(min = 20, max = 2000, message = "Describe it in 20 to 2000 characters: marks, contents, damage...")
        String description,

        @PastOrPresent(message = "The date can't be in the future")
        LocalDate dateLost,

        @Size(max = 200, message = "Keep this under 200 characters")
        String whereLost) {
}
