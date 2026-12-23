package com.foundhive.config;

import java.time.Duration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Lesson 9: settings under {@code foundhive.storage} in application.yml. Where photos are kept.
 *
 * @param endpoint        the storage server's address, like http://localhost:8333 (SeaweedFS on your computer)
 * @param publicEndpoint  the address put inside photo links. Usually the same as {@code endpoint};
 *                        different when the phone reaches the storage by another address (lesson 14)
 * @param region          AWS region. SeaweedFS ignores it, but the AWS library needs one
 * @param bucket          the "folder" all photos go in
 * @param accessKey       the storage user name
 * @param secretKey       the storage password
 * @param createBucket    create the bucket at start-up if it's missing (true on your computer, false in production)
 * @param linkLifetime    how long a photo link works before it expires
 * @param kind            where the photo bytes live: "database" (a table, served by the API) or "s3" (SeaweedFS or S3)
 */
@Validated
@ConfigurationProperties(prefix = "foundhive.storage")
public record StorageProperties(
        @NotBlank String endpoint,
        String publicEndpoint,
        @NotBlank String region,
        @NotBlank String bucket,
        @NotBlank String accessKey,
        @NotBlank String secretKey,
        boolean createBucket,
        @NotNull Duration linkLifetime,
        String kind) {

    /** True when photos are kept in the database and served by the API, not by S3 storage. */
    public boolean inDatabase() {
        return "database".equalsIgnoreCase(kind);
    }

    public String linkEndpoint() {
        return publicEndpoint == null || publicEndpoint.isBlank() ? endpoint : publicEndpoint;
    }
}
