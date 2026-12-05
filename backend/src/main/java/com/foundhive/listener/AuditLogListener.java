package com.foundhive.listener;

import java.time.Clock;
import java.time.Instant;

import com.foundhive.event.AuditableEvent;
import com.foundhive.model.AuditEvent;
import com.foundhive.repository.AuditEventRepository;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Writes one audit log row for every {@link AuditableEvent}.
 *
 * <p>A plain {@code @EventListener} runs straight away, inside the same transaction as the change.
 * So the change and its log row are saved together, or not at all. You can never have an item
 * that was added without a log line, or a log line for an item that was never added.
 *
 * <p>Compare {@link EmailListener}, which waits until after the save on purpose.
 */
@Component
public class AuditLogListener {

    private final AuditEventRepository auditEvents;
    private final Clock clock;

    public AuditLogListener(AuditEventRepository auditEvents, Clock clock) {
        this.auditEvents = auditEvents;
        this.clock = clock;
    }

    @EventListener
    public void on(AuditableEvent event) {
        auditEvents.save(new AuditEvent(event.institutionId(), event.actorUserId(), event.action(),
                event.targetType(), event.targetId(), event.details(), Instant.now(clock)));
    }
}
