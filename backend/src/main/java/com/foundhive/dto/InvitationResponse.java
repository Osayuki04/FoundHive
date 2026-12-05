package com.foundhive.dto;

import java.time.Instant;
import java.util.UUID;

import com.foundhive.model.Invitation;
import com.foundhive.model.Role;

/**
 * An invitation as owners see it. The code itself is never in here: it only goes in the email.
 */
public record InvitationResponse(UUID id, String email, Role role, Instant expiresAt, boolean pending) {

    public static InvitationResponse from(Invitation invitation, Instant now) {
        return new InvitationResponse(invitation.getId(), invitation.getEmail(), invitation.getRole(),
                invitation.getExpiresAt(), invitation.isPending(now));
    }
}
