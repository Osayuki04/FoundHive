package com.foundhive.dto;

import java.util.List;

/**
 * Lesson 10: the front of the public box: whose box this is and how many items are in it.
 *
 * @param itemsInTheBox items anyone can browse
 * @param privateItems  items kept off the list (wallets, cards, IDs): describe yours to find out
 * @param places        the buildings items were found in, for the "where" filter
 */
public record PublicBoxResponse(String institutionName, long itemsInTheBox, long privateItems, List<String> places) {
}
