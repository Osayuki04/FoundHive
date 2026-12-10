package com.foundhive.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Lesson 12: staff hand over an item.
 *
 * @param code      the pickup code the claimant showed (typed or scanned)
 * @param idChecked staff confirm they looked at photo ID and the name matches the claim
 */
public record PickupRequest(
        @NotBlank(message = "Enter or scan the pickup code")
        String code,

        @NotNull(message = "Confirm you checked their photo ID")
        Boolean idChecked) {
}
