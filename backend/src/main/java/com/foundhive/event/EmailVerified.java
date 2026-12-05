package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;

public record EmailVerified(UUID institutionId, UUID userId) implements AuditableEvent {

    @Override
    public UUID actorUserId() {
        return userId;
    }

    @Override
    public AuditAction action() {
        return AuditAction.EMAIL_VERIFIED;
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
        return "Confirmed their email address";
    }
}
