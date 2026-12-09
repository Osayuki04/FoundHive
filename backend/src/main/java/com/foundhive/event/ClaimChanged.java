package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;

/**
 * Lesson 12: one event for every step of a claim (submitted, approved, rejected...). The step is the
 * {@code action}. {@code actorUserId} is null when a member of the public or the nightly job did it:
 * the audit log only records staff by id.
 */
public record ClaimChanged(UUID institutionId, UUID actorUserId, UUID claimId, AuditAction action, String details)
        implements AuditableEvent {

    @Override
    public String targetType() {
        return "CLAIM";
    }

    @Override
    public UUID targetId() {
        return claimId;
    }
}
