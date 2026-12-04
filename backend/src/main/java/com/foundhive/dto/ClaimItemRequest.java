package com.foundhive.dto;

import jakarta.validation.constraints.NotNull;

/**
 * What the app sends to mark an item as claimed.
 *
 * @param version the version of the item the staff member was looking at. If the item has changed
 *                since (someone else claimed it), the claim is refused with 409 Conflict.
 */
public record ClaimItemRequest(
        @NotNull(message = "Send the version of the item you are looking at")
        Long version) {
}
