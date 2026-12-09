package com.foundhive.event;

import java.util.List;
import java.util.UUID;

/**
 * Lesson 8: the nightly job finished one institution. {@code EmailListener} sends its staff one
 * summary email. (Each item also gets its own {@link ItemStatusChanged} for the audit log.)
 *
 * @param staffEmails who to tell: the institution's active owners and staff
 * @param itemLines   one line per item, like "Car keys (found 2026-11-01)"
 */
public record ItemsBecameOverdue(UUID institutionId, String institutionName, List<String> staffEmails,
        List<String> itemLines) {
}
