package com.foundhive.dto;

import com.foundhive.model.ItemStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Lesson 8: staff close an item: RETURNED (handed back), DISPOSED or DONATED (only once overdue),
 * or HANDED_TO_POLICE (any time it's waiting in the box).
 *
 * @param status  the new status
 * @param version the version of the item you are looking at
 * @param note    a short note for the record, like "Owner showed student card"
 */
public record ChangeItemStatusRequest(
        @NotNull(message = "Choose the new status")
        ItemStatus status,

        @NotNull(message = "Send the version of the item you are looking at")
        Long version,

        @Size(max = 500, message = "The note must be 500 characters or fewer")
        String note) {
}
