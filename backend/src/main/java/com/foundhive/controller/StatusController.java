package com.foundhive.controller;

import java.time.Clock;
import java.time.Instant;

import com.foundhive.config.AppProperties;
import com.foundhive.dto.StatusResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * A tiny public endpoint the mobile app can call to check it can reach the API.
 */
@RestController
@RequestMapping("/api/v1/status")
public class StatusController {

    private final AppProperties properties;
    private final Clock clock;

    /**
     * Spring sees this constructor and passes in the beans it needs
     * (constructor injection). We never write {@code new StatusController(...)}.
     *
     * @param properties app name and version from application.yml
     * @param clock      the shared clock bean from {@code AppConfig}
     */
    public StatusController(AppProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Returns the product name, API version and server time.
     *
     * @return the status, turned into JSON by Spring
     */
    @GetMapping
    public StatusResponse status() {
        return new StatusResponse(properties.name(), properties.version(), Instant.now(clock));
    }
}
