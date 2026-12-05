package com.foundhive.service;

import java.util.Locale;

/**
 * One way of writing every email address, so "Sam@Mail.com " and "sam@mail.com" are the same person.
 */
final class EmailAddresses {

    private EmailAddresses() {
    }

    static String normalise(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
