package com.foundhive.dto;

import java.util.UUID;

import com.foundhive.model.Institution;
/**
 * Your own institution, as staff see it.
 *
 * @param publicCode lesson 10: the code inside your QR code
 * @param boxLink    lesson 10: the full link inside your QR code
 */
public record InstitutionResponse(UUID id, String name, String slug, String publicCode, String boxLink) {

    public static InstitutionResponse from(Institution institution, String boxLink) {
        return new InstitutionResponse(institution.getId(), institution.getName(), institution.getSlug(),
                institution.getPublicCode(), boxLink);
    }
}
