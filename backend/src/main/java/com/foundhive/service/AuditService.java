package com.foundhive.service;

import com.foundhive.dto.AuditEventResponse;
import com.foundhive.dto.PageResponse;
import com.foundhive.repository.AuditEventRepository;
import com.foundhive.tenant.TenantContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads the audit log. Writing is done by {@code AuditLogListener}, never by hand.
 */
@Service
public class AuditService {

    private final AuditEventRepository auditEvents;

    public AuditService(AuditEventRepository auditEvents) {
        this.auditEvents = auditEvents;
    }

    /** The current institution's log, newest first. */
    @Transactional(readOnly = true)
    public PageResponse<AuditEventResponse> list(int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt", "id"));
        return PageResponse.from(auditEvents.findByInstitutionId(TenantContext.get(), pageable),
                AuditEventResponse::from);
    }
}
