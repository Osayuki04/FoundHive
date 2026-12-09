package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;
import com.foundhive.model.ItemStatus;

/**
 * Lesson 8: an item moved to a new status. {@code actorUserId} is {@code null} when the app did it
 * by itself (the nightly job).
 */
public record ItemStatusChanged(UUID institutionId, UUID actorUserId, UUID itemId, String itemName,
        ItemStatus from, ItemStatus to) implements AuditableEvent {

    @Override
    public AuditAction action() {
        return to == ItemStatus.OVERDUE && actorUserId == null ? AuditAction.ITEM_OVERDUE
                : AuditAction.ITEM_STATUS_CHANGED;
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
        return "\"" + itemName + "\" " + from + " -> " + to;
    }
}
