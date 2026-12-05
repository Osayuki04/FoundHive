package com.foundhive.dto;

import com.foundhive.model.Role;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(@NotNull(message = "Choose a role: OWNER or STAFF") Role role) {
}
