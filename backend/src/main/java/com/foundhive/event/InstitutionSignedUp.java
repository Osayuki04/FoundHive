package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;

/**
 * A new institution and its owner were created (lesson 5).
 *
 * @param verificationToken the code for the "confirm your email" link. It travels only in memory, to
 *                          the email listener. It is never logged or stored.
 */
public record InstitutionSignedUp(UUID institutionId, String institutionName, UUID ownerId, String ownerEmail,
        String ownerName, String verificationToken) implements AuditableEvent {

    @Override
    public UUID actorUserId() {
        return ownerId;
    }

    @Override
    public AuditAction action() {
        return AuditAction.INSTITUTION_CREATED;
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
        return "Signed up as " + institutionName;
    }

    @Override
    public String toString() {
        // Records print every field by default. Leave the code out, so it never ends up in a log file.
        return "InstitutionSignedUp[institutionId=" + institutionId + ", ownerId=" + ownerId + "]";
    }
}
