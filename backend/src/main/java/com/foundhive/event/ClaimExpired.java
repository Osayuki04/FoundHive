package com.foundhive.event;

/** Lesson 12: an approved item wasn't collected in time and went back in the box. */
public record ClaimExpired(String email, String institutionName, String itemName) {
}
