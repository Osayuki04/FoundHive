package com.foundhive.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Lesson 18: where push notifications go.
 *
 * @param enabled  false to send nothing (handy when you're offline)
 * @param url      Expo's push service
 * @param accessToken optional: an Expo access token, if you turn on "enhanced security" for push
 */
@Validated
@ConfigurationProperties(prefix = "foundhive.push")
public record PushProperties(boolean enabled, @NotBlank String url, String accessToken) {
}
