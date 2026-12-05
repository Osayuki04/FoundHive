package com.foundhive.dto;

import java.util.UUID;

import com.foundhive.model.AppUser;
import com.foundhive.model.Role;

/**
 * A member of staff, as their colleagues see them. Never the password hash.
 */
public record StaffResponse(UUID id, String email, String displayName, Role role, boolean active, long version) {

    public static StaffResponse from(AppUser user) {
        return new StaffResponse(user.getId(), user.getEmail(), user.getDisplayName(), user.getRole(),
                user.isActive(), user.getVersion());
    }
}
