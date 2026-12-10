package com.foundhive.dto;

/**
 * Lesson 10: the front of the public box: whose box this is and how many items are in it.
 */
public record PublicBoxResponse(String institutionName, long itemsInTheBox) {
}
