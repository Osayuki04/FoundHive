package com.foundhive.event;

import java.time.LocalDate;

/** Lesson 11: an item handed in looks like something a person reported lost. Time to email them. */
public record PossibleMatchFound(String email, String institutionName, String itemName, LocalDate dateFound,
        String boxLink) {
}
