package com.foundhive.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings under {@code foundhive.email} in application.yml.
 *
 * @param from        who the emails say they are from
 * @param linkBaseUrl the start of every link we put in an email, like http://localhost:8080
 */
@ConfigurationProperties(prefix = "foundhive.email")
public record EmailProperties(String from, String linkBaseUrl) {
}
