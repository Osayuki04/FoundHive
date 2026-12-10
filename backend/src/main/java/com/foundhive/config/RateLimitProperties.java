package com.foundhive.config;

import java.time.Duration;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Lesson 13: settings under {@code foundhive.rate-limits}.
 *
 * @param enabled  switch every limit on or off (the tests switch them off, except the rate limit test)
 * @param redisUrl where Redis is, like redis://localhost:6379
 * @param limits   each limit by name, like "login": 10 requests per 1 minute
 */
@ConfigurationProperties(prefix = "foundhive.rate-limits")
public record RateLimitProperties(boolean enabled, String redisUrl, Map<String, Limit> limits) {

    /** "{@code requests} requests per {@code per}", like 10 per 1 minute. */
    public record Limit(int requests, Duration per) {
    }

    public Limit limit(String name) {
        Limit limit = limits == null ? null : limits.get(name);
        if (limit == null) {
            throw new IllegalStateException("No rate limit called '" + name + "' in application.yml");
        }
        return limit;
    }
}
