package com.foundhive.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Lesson 8: what staff can change about an item after adding it. Leave a field out (or send
 * {@code null}) to keep it as it is. Send {@code ""} to clear a text field.
 *
 * @param photoPublic lesson 9: true to let the public see the photo, false to hide it
 * @param hidden      true to take the item off the public list, false to list it again
 * @param deskId      the desk people collect it from
 * @param storedAt    exactly where it is, like "Drawer 2". Send "" to clear it.
 * @param version the version of the item you are looking at, so two people can't overwrite each other
 */
public record UpdateItemRequest(
        @NotNull(message = "Send the version of the item you are looking at")
        Long version,

        @Size(max = 1000, message = "Description must be 1000 characters or fewer")
        String description,

        @Size(max = 1000, message = "Private details must be 1000 characters or fewer")
        String privateDetails,

        LocalDate dueDate,

        Boolean photoPublic,

        Boolean hidden,

        UUID deskId,

        @Size(max = 100, message = "Keep the storage spot under 100 characters")
        String storedAt) {
}
