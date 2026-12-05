package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;
import com.foundhive.model.Role;

public record InvitationAccepted(UUID institutionId, UUID userId, String email, Role role)
        implements AuditableEvent {

    @Override
    public UUID actorUserId() {
        return userId;
    }

    @Override
    public AuditAction action() {
        return AuditAction.INVITATION_ACCEPTED;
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
        return email + " joined as " + role;
    }
}
