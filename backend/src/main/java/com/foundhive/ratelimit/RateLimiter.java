package com.foundhive.ratelimit;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;

import com.foundhive.config.RateLimitProperties.Limit;
import com.foundhive.config.RateLimitProperties;
import com.foundhive.exception.TooManyRequestsException;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.ConsumptionProbe;
import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.proxy.ProxyManager;
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce;
import io.lettuce.core.RedisClient;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

/**
 * Lesson 13: "you can do this 10 times a minute".
 *
 * <p>It works like a bucket of tokens. Each request takes one token out. Tokens drip back in at a
 * steady speed (10 per minute = one every 6 seconds). An empty bucket means "wait". This is called a
 * <b>token bucket</b>, and Bucket4j does the maths.
 *
 * <p>The buckets live in Redis, not in the app's memory. With two copies of the app running (lesson
 * 20), an attacker can't get double the tries by being sent to each copy in turn: they share one bucket.
 *
 * <p><b>If Redis is down, we let requests through</b> ("fail open") and log a warning. The other choice,
 * refusing every login because the rate limiter is broken, would turn a Redis problem into a full
 * outage. Passwords, BCrypt and the 5-guess limit on codes still protect accounts meanwhile.
 */
@Component
public class RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);

    /** After Redis fails, wait this long before trying to connect again. */
    private static final Duration RECONNECT_PAUSE = Duration.ofSeconds(10);

    private final RateLimitProperties properties;
    /** Lesson 19: "failing open" is safe for a short while, but someone must notice. Alerts watch this. */
    private final Counter unavailable;
    private RedisClient redis;
    private ProxyManager<byte[]> buckets;
    private Instant nextConnectAttempt = Instant.MIN;

    public RateLimiter(RateLimitProperties properties, MeterRegistry metrics) {
        this.properties = properties;
        this.unavailable = Counter.builder("foundhive.ratelimit.unavailable")
                .description("Requests let through because Redis could not be reached")
                .register(metrics);
    }

    /**
     * Takes one token from the bucket {@code limitName:key}, or throws 429.
     *
     * @param limitName which limit, like "login" (see application.yml)
     * @param key       who it counts for, like an IP address or an email
     */
    public void check(String limitName, String key) {
        ConsumptionProbe probe = take(limitName, key);
        if (probe != null && !probe.isConsumed()) {
            long seconds = TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1;
            throw new TooManyRequestsException("Too many tries. Please wait " + describe(seconds) + " and try again.",
                    seconds);
        }
    }

    /** Like {@link #check}, but answers true or false instead of throwing. */
    public boolean tryTake(String limitName, String key) {
        ConsumptionProbe probe = take(limitName, key);
        return probe == null || probe.isConsumed();
    }

    /** @return the result, or null if limits are off or Redis can't be reached (let it through) */
    private ConsumptionProbe take(String limitName, String key) {
        if (!properties.enabled()) {
            return null;
        }
        Limit limit = properties.limit(limitName);
        try {
            ProxyManager<byte[]> manager = buckets();
            if (manager == null) {
                unavailable.increment();
                return null;
            }
            BucketConfiguration configuration = BucketConfiguration.builder()
                    .addLimit(Bandwidth.builder()
                            .capacity(limit.requests())
                            .refillGreedy(limit.requests(), limit.per())
                            .build())
                    .build();
            byte[] bucketKey = ("rate:" + limitName + ":" + key).getBytes(StandardCharsets.UTF_8);
            return manager.getProxy(bucketKey, () -> configuration).tryConsumeAndReturnRemaining(1);
        } catch (RuntimeException e) {
            log.warn("Rate limiter unavailable, letting the request through: {}", e.getMessage());
            unavailable.increment();
            disconnect();
            return null;
        }
    }

    /** Connects to Redis the first time it's needed, so the app can start while Redis is still starting. */
    private synchronized ProxyManager<byte[]> buckets() {
        if (buckets != null) {
            return buckets;
        }
        if (Instant.now().isBefore(nextConnectAttempt)) {
            return null;
        }
        try {
            redis = RedisClient.create(properties.redisUrl());
            buckets = Bucket4jLettuce.casBasedBuilder(redis)
                    // Redis deletes a bucket once it would be full again anyway: no need to remember it.
                    .expirationAfterWrite(ExpirationAfterWriteStrategy
                            .basedOnTimeForRefillingBucketUpToMax(Duration.ofSeconds(10)))
                    .requestTimeout(Duration.ofMillis(500))
                    .build();
            return buckets;
        } catch (RuntimeException e) {
            log.warn("Can't reach Redis at {}: {}", properties.redisUrl(), e.getMessage());
            disconnect();
            return null;
        }
    }

    private synchronized void disconnect() {
        buckets = null;
        nextConnectAttempt = Instant.now().plus(RECONNECT_PAUSE);
        if (redis != null) {
            redis.shutdownAsync();
            redis = null;
        }
    }

    @PreDestroy
    synchronized void close() {
        if (redis != null) {
            redis.shutdown();
        }
    }

    private static String describe(long seconds) {
        return seconds < 90 ? seconds + " seconds" : ((seconds + 59) / 60) + " minutes";
    }
}
