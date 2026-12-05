package com.foundhive.dto;

import java.util.UUID;

import com.foundhive.model.Role;

/**
 * "Who am I?": the logged-in person and their institution.
 */
public record MeResponse(UUID id, String email, String displayName, Role role, InstitutionResponse institution) {
}
