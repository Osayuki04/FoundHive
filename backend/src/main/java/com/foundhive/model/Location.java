package com.foundhive.model;

import jakarta.persistence.Embeddable;

/**
 * Where an item was found. It has no table of its own: its two fields are stored as the
 * {@code building} and {@code room} columns of the items table.
 *
 * @param building the building, e.g. "Library"
 * @param room     the room or area, e.g. "2nd floor quiet zone"
 */
@Embeddable
public record Location(String building, String room) {

    @Override
    public String toString() {
        return building + ", " + room;
    }
}
