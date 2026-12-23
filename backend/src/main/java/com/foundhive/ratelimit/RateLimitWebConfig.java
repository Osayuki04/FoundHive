package com.foundhive.ratelimit;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Lesson 13: which addresses get which per-IP limit. The numbers are in application.yml.
 *
 * <p>{@code order(-10)}: run before the tenant interceptors, so even a flood of made-up QR codes is
 * stopped before it reaches the database.
 */
@Configuration
public class RateLimitWebConfig implements WebMvcConfigurer {

    private final RateLimiter rateLimiter;

    public RateLimitWebConfig(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        limit(registry, "login", "POST", "/api/v1/auth/login", "/api/v1/public/login", "/api/v1/auth/supabase");
        limit(registry, "signup", "POST", "/api/v1/signup", "/api/v1/invitations/accept");
        limit(registry, "email-code", "POST", "/api/v1/public/login-code", "/api/v1/auth/resend-verification");
        limit(registry, "refresh", "POST", "/api/v1/auth/refresh");
        limit(registry, "public-browse", "GET", "/api/v1/public/boxes/**", "/api/v1/public/institutions", "/b/*");
        limit(registry, "public-write", "POST", "/api/v1/public/boxes/**");
        limit(registry, "waitlist", "POST", "/api/v1/public/waitlist");
        limit(registry, "uploads", "POST", "/api/v1/institutions/*/items/*/photo");
    }

    private void limit(InterceptorRegistry registry, String limitName, String method, String... paths) {
        registry.addInterceptor(new RateLimitInterceptor(rateLimiter, limitName, method))
                .addPathPatterns(paths)
                .order(-10);
    }
}
