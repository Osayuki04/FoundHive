package com.foundhive.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * What an invited person sends to join: the code from their email, their name and a password.
 */
public record AcceptInvitationRequest(
        @NotBlank(message = "Paste the code from your invitation email") String token,

        @NotBlank(message = "Tell us your name")
        @Size(max = 80, message = "Your name must be 80 characters or fewer")
        String yourName,

        @NotBlank(message = "Choose a password")
        @Size(min = 12, max = 64, message = "Password must be 12 to 64 characters")
        String password) {

    @Override
    public String toString() {
        return "AcceptInvitationRequest[yourName=" + yourName + "]";
    }
}
