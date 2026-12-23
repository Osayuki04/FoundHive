package com.foundhive.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashMap;
import java.util.Map;

import com.foundhive.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;

/** Which answers from Supabase's "whose token is this?" we accept. No network needed. */
class SupabaseAuthTest {

    private static Map<String, Object> user(String provider, String email, Object confirmedAt) {
        Map<String, Object> user = new HashMap<>();
        user.put("email", email);
        user.put("email_confirmed_at", confirmedAt);
        user.put("app_metadata", Map.of("provider", provider));
        // Anyone can write anything here about themselves, so it must never count.
        user.put("user_metadata", Map.of("email_verified", true));
        return user;
    }

    @Test
    void aConfirmedGoogleOrMicrosoftEmailIsAcceptedAndTidied() {
        assertThat(SupabaseAuth.fromSupabase(user("google", " Sam@Example.COM ", "2026-12-22T10:00:00Z")))
                .isEqualTo(new SupabaseAuth.SupabaseUser("sam@example.com", "google"));
        assertThat(SupabaseAuth.fromSupabase(user("azure", "sam@example.com", "2026-12-22T10:00:00Z")).provider())
                .isEqualTo("azure");
    }

    @Test
    void anUnconfirmedEmailIsRefusedEvenIfTheProfileSaysOtherwise() {
        assertThatThrownBy(() -> SupabaseAuth.fromSupabase(user("azure", "sam@example.com", null)))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Microsoft");
    }

    @Test
    void otherWaysOfSigningInAtSupabaseAreRefused() {
        assertThatThrownBy(() -> SupabaseAuth.fromSupabase(user("email", "sam@example.com", "2026-12-22T10:00:00Z")))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> SupabaseAuth.fromSupabase(Map.of("email", "sam@example.com")))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> SupabaseAuth.fromSupabase(null)).isInstanceOf(UnauthorizedException.class);
    }
}
