package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;

/**
 * Something that happened which belongs in the audit log.
 *
 * <p>Every event below says what happened. {@code AuditLogListener} turns each one into a row.
 */
public interface AuditableEvent {

    UUID institutionId();

    /** Who did it, or {@code null} if nobody was logged in. */
    UUID actorUserId();

    AuditAction action();

    /** What kind of thing it was done to, like "ITEM" or "USER". */
    String targetType();

    UUID targetId();

    /** A short sentence for people reading the log. Never a password or a code. */
    String details();
}
