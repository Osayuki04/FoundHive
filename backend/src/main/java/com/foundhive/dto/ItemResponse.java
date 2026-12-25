package com.foundhive.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.foundhive.model.Item;
import com.foundhive.model.ItemStatus;
import com.foundhive.model.Location;

/**
 * What the API sends back about an item <b>to staff</b>. We choose every field on purpose.
 *
 * <p>Sending the {@link Item} entity itself would be risky: every new field we add to the entity
 * (like {@code privateDetails} in lesson 8) would suddenly be sent to the whole world. The public
 * get a much smaller record, {@code PublicItemResponse} (lesson 10).
 */
public record ItemResponse(
        UUID id,
        String category,
        String name,
        String description,
        String privateDetails,
        LocalDate dateFound,
        LocalDate dueDate,
        boolean overdue,
        ItemStatus status,
        Instant statusChangedAt,
        String statusNote,
        String building,
        String room,
        UUID addedBy,
        String photoUrl,
        boolean photoPublic,
        boolean hidden,
        UUID deskId,
        String storedAt,
        long version) {

    /**
     * Copies the fields we want to show from an entity.
     *
     * @param item  the entity
     * @param today    today's date, used to work out if the item is overdue
     * @param photoUrl a temporary link to the photo (lesson 9), or null
     */
    public static ItemResponse from(Item item, LocalDate today, String photoUrl) {
        Location location = item.getLocation();
        return new ItemResponse(
                item.getId(),
                item.getCategory(),
                item.getName(),
                item.getDescription(),
                item.getPrivateDetails(),
                item.getDateFound(),
                item.getDueDate(),
                item.isOverdue(today),
                item.getStatus(),
                item.getStatusChangedAt(),
                item.getStatusNote(),
                location == null ? null : location.building(),
                location == null ? null : location.room(),
                item.getAddedBy(),
                photoUrl,
                item.isPhotoPublic(),
                item.isHidden(),
                item.getDeskId(),
                item.getStoredAt(),
                item.getVersion());
    }
}
