package com.foundhive.dto;

import java.time.Instant;
import java.util.UUID;

import com.foundhive.model.AuditAction;
import com.foundhive.model.AuditEvent;

public record AuditEventResponse(UUID id, Instant occurredAt, AuditAction action, UUID actorUserId,
        String targetType, UUID targetId, String details) {

    public static AuditEventResponse from(AuditEvent event) {
        return new AuditEventResponse(event.getId(), event.getOccurredAt(), event.getAction(),
                event.getActorUserId(), event.getTargetType(), event.getTargetId(), event.getDetails());
    }
}
