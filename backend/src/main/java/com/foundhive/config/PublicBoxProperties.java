package com.foundhive.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Lesson 10: settings under {@code foundhive.public-box} in application.yml.
 *
 * @param linkBaseUrl the start of the link inside every QR code, like https://foundhive.app
 *                    (the code is added after "/b/")
 */
@ConfigurationProperties(prefix = "foundhive.public-box")
public record PublicBoxProperties(String linkBaseUrl) {

    /** The full link printed in an institution's QR code. */
    public String linkFor(String publicCode) {
        return linkBaseUrl + "/b/" + publicCode;
    }
}
