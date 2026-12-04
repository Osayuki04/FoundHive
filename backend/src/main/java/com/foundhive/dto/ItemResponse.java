package com.foundhive.dto;

import java.time.LocalDate;
import java.util.UUID;

import com.foundhive.model.Item;
import com.foundhive.model.ItemStatus;
import com.foundhive.model.Location;
/**
 * What the API sends back about an item. We choose every field on purpose.
 *
 * <p>Sending the {@link Item} entity itself would be risky: every new field we add to the entity
 * (say, a private note for staff) would suddenly be sent to the whole world.
 */
public record ItemResponse(
        UUID id,
        String category,
        String name,
        String description,
        LocalDate dateFound,
        LocalDate dueDate,
        boolean overdue,
        ItemStatus status,
        String building,
        String room,
        long version) {

    /**
     * Copies the fields we want to show from an entity.
     *
     * @param item  the entity
     * @param today today's date, used to work out if the item is overdue
     */
    public static ItemResponse from(Item item, LocalDate today) {
        Location location = item.getLocation();
        return new ItemResponse(
                item.getId(),
                item.getCategory(),
                item.getName(),
                item.getDescription(),
                item.getDateFound(),
                item.getDueDate(),
                item.isOverdue(today),
                item.getStatus(),
                location == null ? null : location.building(),
                location == null ? null : location.room(),
                item.getVersion());
    }
}
