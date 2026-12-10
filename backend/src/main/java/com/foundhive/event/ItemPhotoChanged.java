package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;

/**
 * Lesson 9: staff added, replaced or removed an item's photo.
 *
 * @param what       words for the log, like "added a photo to"
 * @param oldPhotoKey the photo that's no longer used, to delete from storage once this is saved (or null)
 */
public record ItemPhotoChanged(UUID institutionId, UUID actorUserId, UUID itemId, String itemName, String what,
        String oldPhotoKey) implements AuditableEvent {

    @Override
    public AuditAction action() {
        return AuditAction.ITEM_PHOTO_CHANGED;
    }

    @Override
    public String targetType() {
        return "ITEM";
    }

    @Override
    public UUID targetId() {
        return itemId;
    }

    @Override
    public String details() {
        String sentence = what.substring(0, 1).toUpperCase() + what.substring(1);
        return sentence + " \"" + itemName + "\"";
    }
}
