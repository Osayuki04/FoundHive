package com.foundhive.dto;

import java.util.UUID;

import com.foundhive.model.Desk;

/**
 * What the API sends back about a desk.
 */
public record DeskResponse(UUID id, String name, String openingHours, long version) {

    public static DeskResponse from(Desk desk) {
        return new DeskResponse(desk.getId(), desk.getName(), desk.getOpeningHours(), desk.getVersion());
    }
}
