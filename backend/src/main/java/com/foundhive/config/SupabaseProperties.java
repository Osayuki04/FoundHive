package com.foundhive.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings under {@code foundhive.supabase} in application.yml. They come from C:\FoundHive\.env.supabase.
 *
 * <p>Both empty means "Google and Microsoft sign-in is switched off": the rest of FoundHive works as before.
 *
 * @param url            the project's address, like https://abcd.supabase.co (SUPABASE_URL)
 * @param publishableKey the project's publishable key (SUPABASE_PUBLISHABLE_KEY). Safe to share: it only
 *                       identifies the project.
 */
@ConfigurationProperties(prefix = "foundhive.supabase")
public record SupabaseProperties(String url, String publishableKey) {

    public boolean isConfigured() {
        return url != null && !url.isBlank() && publishableKey != null && !publishableKey.isBlank();
    }
}
