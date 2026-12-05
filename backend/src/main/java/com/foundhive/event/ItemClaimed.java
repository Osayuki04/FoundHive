package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;

public record ItemClaimed(UUID institutionId, UUID actorUserId, UUID itemId, String itemName)
        implements AuditableEvent {

    @Override
    public AuditAction action() {
        return AuditAction.ITEM_CLAIMED;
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
        return "Handed back \"" + itemName + "\"";
    }
}
