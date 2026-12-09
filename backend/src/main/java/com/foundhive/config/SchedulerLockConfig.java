package com.foundhive.config;

import javax.sql.DataSource;

import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Lesson 20: one nightly job at a time, however many copies of the app are running.
 *
 * <p>Like a "room booked" sign on a meeting-room door: the first copy to arrive writes its name and
 * an end time in the {@code shedlock} table; the others see the sign and walk away.
 *
 * <p>{@code defaultLockAtMostFor}: if the copy holding the lock crashes mid-job, the sign expires
 * after 30 minutes, so tomorrow's job isn't blocked for ever.
 */
@Configuration
@EnableSchedulerLock(defaultLockAtMostFor = "PT30M")
public class SchedulerLockConfig {

    @Bean
    public LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(dataSource))
                // Use the database's clock, not each server's: two servers' clocks never quite agree.
                .usingDbTime()
                .build());
    }
}
