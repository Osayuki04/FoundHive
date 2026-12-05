package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;

public record StaffRemoved(UUID institutionId, UUID actorUserId, UUID userId, String email)
        implements AuditableEvent {

    @Override
    public AuditAction action() {
        return AuditAction.STAFF_REMOVED;
    }

    @Override
    public String targetType() {
        return "USER";
    }

    @Override
    public UUID targetId() {
        return userId;
    }

    @Override
    public String details() {
        return "Removed " + email;
    }
}
