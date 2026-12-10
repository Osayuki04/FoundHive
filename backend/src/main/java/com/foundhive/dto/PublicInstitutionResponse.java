package com.foundhive.dto;

/**
 * One institution in the public directory: enough to show it in a list and open its box.
 *
 * @param name          the institution's name, like "Riverside University Library"
 * @param publicCode    the code inside its QR code; the app opens /box/{publicCode} with it
 * @param itemsInTheBox how many items are waiting to be collected
 */
public record PublicInstitutionResponse(String name, String publicCode, long itemsInTheBox) {
}
