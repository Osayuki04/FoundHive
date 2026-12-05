package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;
import com.foundhive.model.Role;

public record StaffRoleChanged(UUID institutionId, UUID actorUserId, UUID userId, String email, Role from, Role to)
        implements AuditableEvent {

    @Override
    public AuditAction action() {
        return AuditAction.STAFF_ROLE_CHANGED;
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
        return email + " changed from " + from + " to " + to;
    }
}
