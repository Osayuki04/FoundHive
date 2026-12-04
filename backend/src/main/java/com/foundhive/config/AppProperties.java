package com.foundhive.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings under {@code foundhive.app} in application.yml, loaded into a typed record.
 *
 * @param name    the product name shown to clients
 * @param version the API version string
 */
@ConfigurationProperties(prefix = "foundhive.app")
public record AppProperties(String name, String version) {
}
