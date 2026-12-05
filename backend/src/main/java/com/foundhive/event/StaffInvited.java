package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;
import com.foundhive.model.Role;

/**
 * An owner invited someone (lesson 7).
 *
 * @param invitationToken the code for the email. Only in memory, never stored or logged.
 */
public record StaffInvited(UUID institutionId, String institutionName, UUID actorUserId, String inviterName,
        UUID invitationId, String email, Role role, String invitationToken) implements AuditableEvent {

    @Override
    public AuditAction action() {
        return AuditAction.STAFF_INVITED;
    }

    @Override
    public String targetType() {
        return "INVITATION";
    }

    @Override
    public UUID targetId() {
        return invitationId;
    }

    @Override
    public String details() {
        return "Invited " + email + " as " + role;
    }

    @Override
    public String toString() {
        return "StaffInvited[institutionId=" + institutionId + ", invitationId=" + invitationId + "]";
    }
}
