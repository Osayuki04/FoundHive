package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;

/**
 * Lesson 8: staff changed an item. {@code whatChanged} names the fields, never their contents,
 * because private details must not leak into the log.
 */
public record ItemUpdated(UUID institutionId, UUID actorUserId, UUID itemId, String itemName, String whatChanged)
        implements AuditableEvent {

    @Override
    public AuditAction action() {
        return AuditAction.ITEM_UPDATED;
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
        return "Changed " + whatChanged + " of \"" + itemName + "\"";
    }
}
