package com.foundhive.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import java.time.Duration;
import java.util.Map;

import com.foundhive.config.RateLimitProperties.Limit;
import com.foundhive.config.RateLimitProperties;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

/**
 * Lesson 13: a plain unit test, no Spring and no Docker. Nothing listens on port 1, so Redis is
 * "down"; the limiter must let requests through instead of breaking logins.
 */
class RateLimiterTest {

    @Test
    void whenRedisIsDownRequestsAreLetThrough() {
        RateLimitProperties properties = new RateLimitProperties(true, "redis://localhost:1",
                Map.of("login", new Limit(1, Duration.ofMinutes(1))));
        // Lesson 19: a meter registry that just keeps the numbers in memory, so we can read them.
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        RateLimiter limiter = new RateLimiter(properties, metrics);

        assertThatCode(() -> {
            limiter.check("login", "10.0.0.1");
            limiter.check("login", "10.0.0.1");   // would be over the limit, if Redis were up
        }).doesNotThrowAnyException();
        // ...but it was counted, so an alert can tell someone (lesson 19).
        assertThat(metrics.counter("foundhive.ratelimit.unavailable").count()).isEqualTo(2);
    }
}
