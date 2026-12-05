package com.foundhive.email;

/**
 * Sends one plain-text email.
 *
 * <p>It's an interface so the tests can swap in a pretend sender that just remembers the emails,
 * instead of needing a real mail server.
 */
public interface EmailSender {

    void send(String to, String subject, String body);
}
