package com.foundhive.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Lesson 18: "send notifications to this phone". The app gets the token from Expo.
 */
public record PushTokenRequest(
        @NotBlank(message = "Send the phone's push token")
        @Size(max = 200)
        @Pattern(regexp = "^Expo(nent)?PushToken\\[[A-Za-z0-9_-]+]$", message = "That isn't an Expo push token")
        String token) {
}
