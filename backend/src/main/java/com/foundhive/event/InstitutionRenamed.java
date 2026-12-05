package com.foundhive.event;

import java.util.UUID;

import com.foundhive.model.AuditAction;

public record InstitutionRenamed(UUID institutionId, UUID actorUserId, String oldName, String newName)
        implements AuditableEvent {

    @Override
    public AuditAction action() {
        return AuditAction.INSTITUTION_RENAMED;
    }

    @Override
    public String targetType() {
        return "INSTITUTION";
    }

    @Override
    public UUID targetId() {
        return institutionId;
    }

    @Override
    public String details() {
        return "Renamed from \"" + oldName + "\" to \"" + newName + "\"";
    }
}
