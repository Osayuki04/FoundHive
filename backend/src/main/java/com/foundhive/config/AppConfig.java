package com.foundhive.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Beans that the whole application shares.
 */
@Configuration
// Lesson 8: lets methods marked @Scheduled run by themselves on a timetable.
@EnableScheduling
public class AppConfig {

    /**
     * The one clock the app reads the time from. Code asks for a {@link Clock}
     * instead of calling {@code Instant.now()} directly, so tests can pass in a
     * fixed clock and check dates exactly (we need this for due and overdue items).
     *
     * @return the system clock in UTC
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
