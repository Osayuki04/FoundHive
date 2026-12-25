package com.foundhive.dto;

import java.time.LocalDate;
import java.util.UUID;

import com.foundhive.model.ItemCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * What the app must send to add a found item. This is the "form" the outside world fills in.
 *
 * <p>It is NOT the {@link com.foundhive.model.Item} entity. The outside world never touches the entity directly, so it
 * can't set things it shouldn't, like the id, the status or the version.
 *
 * <p>The annotations are the rules. Spring checks them before our code runs, and answers
 * 400 Bad Request with the message if one is broken.
 *
 * <p>The fields after {@code room} only matter for some categories, so they may be left out.
 */
public record CreateItemRequest(
        @NotNull(message = "Choose a category")
        ItemCategory category,

        @NotBlank(message = "Give the item a name")
        @Size(max = 120, message = "Name must be 120 characters or fewer")
        String name,

        @Size(max = 1000, message = "Description must be 1000 characters or fewer")
        String description,

        // Lesson 8: only staff ever see this. Put the details a real owner would know here.
        @Size(max = 1000, message = "Private details must be 1000 characters or fewer")
        String privateDetails,

        @NotNull(message = "Say which day the item was found")
        @PastOrPresent(message = "The date found can't be in the future")
        LocalDate dateFound,

        // Lesson 8: leave it out to use the category's usual holding period.
        LocalDate dueDate,

        // true keeps it off the public list (wallets, cards, phones). Documents are always hidden.
        Boolean hidden,

        // Where it's kept: the desk people collect it from, and the exact spot.
        UUID deskId,
        @Size(max = 100, message = "Keep the storage spot under 100 characters") String storedAt,

        @Size(max = 100) String building,
        @Size(max = 100) String room,

        // Category-specific extras
        @Size(max = 100) String brand,               // ELECTRONICS, BAG
        @Size(max = 100) String serialNumber,        // ELECTRONICS
        @Size(max = 20) String size,                 // CLOTHING
        @Size(max = 50) String colour,               // CLOTHING, BAG, ACCESSORY
        @Size(max = 50) String documentType,         // DOCUMENT
        @Size(max = 120) String ownerName,           // DOCUMENT
        @Size(max = 500) String contentsDescription, // BAG
        @Size(max = 50) String accessoryType,        // ACCESSORY
        @Size(max = 50) String material,             // JEWELLERY

        @PositiveOrZero(message = "Value can't be negative")
        Integer estimatedValue,                      // JEWELLERY

        @Positive(message = "There must be at least 1 key")
        Integer numberOfKeys,                        // KEYS

        Boolean hasKeyring,                          // KEYS
        @Size(max = 50) String kind                  // OTHER
) {
}
