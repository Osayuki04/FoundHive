package com.foundhive.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequest(@NotBlank(message = "Send your refresh token") String refreshToken) {

    @Override
    public String toString() {
        return "RefreshRequest[]";
    }
}
