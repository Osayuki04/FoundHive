package com.foundhive.status;

import java.time.Instant;

/**
 * What {@code GET /api/v1/status} sends back. A record is a small immutable class:
 * Java writes the constructor, getters, equals, hashCode and toString for us.
 *
 * @param name       product name
 * @param version    API version
 * @param serverTime the server's current time, in UTC
 */
public record StatusResponse(String name, String version, Instant serverTime) {
}
