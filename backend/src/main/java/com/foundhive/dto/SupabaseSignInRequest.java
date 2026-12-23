package com.foundhive.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * "I signed in with Google or Microsoft at Supabase. Here's the token it gave me; let me in."
 *
 * @param accessToken the Supabase access token from the app's sign-in
 * @param as          STAFF (an existing staff account with this email) or CLAIMANT (a member of the public)
 */
public record SupabaseSignInRequest(
        @NotBlank(message = "Send the access token from your sign-in") String accessToken,
        @NotNull(message = "Say whether you're signing in as STAFF or CLAIMANT") As as) {

    public enum As { STAFF, CLAIMANT }

    @Override
    public String toString() {
        return "SupabaseSignInRequest[as=" + as + "]";
    }
}
