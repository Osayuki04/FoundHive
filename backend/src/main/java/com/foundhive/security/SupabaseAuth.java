package com.foundhive.security;

import java.time.Duration;
import java.util.Map;
import java.util.Set;

import com.foundhive.config.SupabaseProperties;
import com.foundhive.exception.UnauthorizedException;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Checks a sign-in that happened at Supabase (with Google or Microsoft) and says whose email it proves.
 *
 * <p>We don't read the Supabase token ourselves: we ask Supabase's own server "whose token is this?"
 * ({@code GET /auth/v1/user}). That answer is the source of truth. It refuses expired, forged and
 * signed-out tokens, and it tells us whether the email was confirmed, from fields the person can't edit
 * (unlike {@code user_metadata}, which anyone can change about themselves).
 */
@Component
public class SupabaseAuth {

    /** The only sign-in methods we accept. Supabase calls Microsoft "azure". */
    static final Set<String> PROVIDERS = Set.of("google", "azure");

    /** Who the token belongs to. {@code email} is lower-case and confirmed by the provider. */
    public record SupabaseUser(String email, String provider) {
    }

    private final SupabaseProperties properties;
    private final RestClient http;

    public SupabaseAuth(SupabaseProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(Duration.ofSeconds(5));
        timeouts.setReadTimeout(Duration.ofSeconds(10));
        this.http = RestClient.builder().requestFactory(timeouts).build();
    }

    public SupabaseUser verify(String accessToken) {
        if (!properties.isConfigured()) {
            throw new UnauthorizedException("Google and Microsoft sign-in isn't switched on for this server.");
        }
        Map<?, ?> user;
        try {
            user = http.get()
                    .uri(properties.url().replaceAll("/+$", "") + "/auth/v1/user")
                    .header("apikey", properties.publishableKey())
                    .header("Authorization", "Bearer " + accessToken)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        throw new UnauthorizedException("That sign-in has expired or isn't valid. Try again.");
                    })
                    .body(Map.class);
        } catch (RestClientException e) {
            throw new UnauthorizedException("We couldn't check your sign-in with Supabase just now. Try again.");
        }
        return fromSupabase(user);
    }

    /** Package-private so the rules can be tested without a network. */
    static SupabaseUser fromSupabase(Map<?, ?> user) {
        if (user == null) {
            throw new UnauthorizedException("That sign-in isn't valid. Try again.");
        }
        String provider = user.get("app_metadata") instanceof Map<?, ?> app && app.get("provider") instanceof String p
                ? p : null;
        if (provider == null || !PROVIDERS.contains(provider)) {
            throw new UnauthorizedException("Sign in with Google or Microsoft.");
        }
        Object email = user.get("email");
        if (!(email instanceof String address) || address.isBlank() || user.get("email_confirmed_at") == null) {
            throw new UnauthorizedException("Your " + (provider.equals("azure") ? "Microsoft" : "Google")
                    + " account didn't share a confirmed email address, so we can't sign you in with it.");
        }
        return new SupabaseUser(address.strip().toLowerCase(java.util.Locale.ROOT), provider);
    }
}
