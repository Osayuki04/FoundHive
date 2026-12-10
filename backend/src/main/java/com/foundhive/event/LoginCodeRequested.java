package com.foundhive.event;

/**
 * Lesson 11: someone asked for a login code. Not written to the audit log: it belongs to no
 * institution, and the log must never hold codes.
 */
public record LoginCodeRequested(String email, String code, long minutesValid) {

    @Override
    public String toString() {
        return "LoginCodeRequested[email=" + email + "]";   // never print the code in logs
    }
}
