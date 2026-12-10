package com.foundhive.dto;

import java.time.Instant;

/**
 * Lesson 12: the code the claimant shows at the desk (the app shows it as a QR code too).
 *
 * @param code     8 characters. Only shown now: we store a hash of it, so even we can't show it again.
 * @param pickupBy the last moment to collect the item
 */
public record PickupCodeResponse(String code, Instant pickupBy) {

    @Override
    public String toString() {
        return "PickupCodeResponse[pickupBy=" + pickupBy + "]";
    }
}
