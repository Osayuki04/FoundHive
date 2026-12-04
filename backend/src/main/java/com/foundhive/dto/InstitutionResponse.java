package com.foundhive.dto;

import java.util.UUID;

import com.foundhive.model.Institution;
public record InstitutionResponse(UUID id, String name, String slug) {

    public static InstitutionResponse from(Institution institution) {
        return new InstitutionResponse(institution.getId(), institution.getName(), institution.getSlug());
    }
}
