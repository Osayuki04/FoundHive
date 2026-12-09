package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;

/** Lesson 10: an owner made a new QR code. Old posters no longer work. */
public record PublicCodeChanged(UUID institutionId, UUID actorUserId) implements AuditableEvent {

    @Override
    public AuditAction action() {
        return AuditAction.PUBLIC_CODE_CHANGED;
    }

    @Override
    public String targetType() {
        return "INSTITUTION";
    }

    @Override
    public UUID targetId() {
        return institutionId;
    }

    @Override
    public String details() {
        return "Made a new QR code; old posters stop working";
    }
}
