package com.foundhive.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Lesson 12: staff approve or reject a claim.
 *
 * @param version the version of the claim you looked at
 * @param reason  required when rejecting: the claimant will read it, so be kind and clear
 */
public record DecisionRequest(
        @NotNull(message = "Send the version of the claim you are looking at")
        Long version,

        @Size(max = 500, message = "Keep the reason under 500 characters")
        String reason) {
}
