package com.foundhive.event;

import java.util.UUID;

/**
 * Someone asked for a new "confirm your email" link (lesson 5). Not audited: it changes nothing.
 */
public record VerificationEmailRequested(UUID userId, String email, String displayName, String verificationToken) {

    @Override
    public String toString() {
        return "VerificationEmailRequested[userId=" + userId + "]";
    }
}
