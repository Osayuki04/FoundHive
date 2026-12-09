package com.foundhive.dto;

import java.time.LocalDate;
import java.util.UUID;

import com.foundhive.model.Item;
import com.foundhive.model.Location;

/**
 * Lesson 10: what <b>members of the public</b> see about an item. Much less than staff see
 * ({@link ItemResponse}).
 *
 * <p>Left out on purpose: private details, brand, serial number, colour, size, the room, notes, who
 * added it. Those are exactly the things a real owner can describe and a liar can't. If we showed
 * them, anyone could "prove" an item is theirs by reading this screen.
 *
 * @param photoUrl a temporary link, only if staff made the photo public; otherwise null
 */
public record PublicItemResponse(
        UUID id,
        String category,
        String name,
        String description,
        LocalDate dateFound,
        String building,
        String photoUrl) {

    public static PublicItemResponse from(Item item, String photoUrl) {
        Location location = item.getLocation();
        return new PublicItemResponse(
                item.getId(),
                item.getCategory(),
                item.getName(),
                item.getDescription(),
                item.getDateFound(),
                location == null ? null : location.building(),
                item.isPhotoPublic() ? photoUrl : null);
    }
}
