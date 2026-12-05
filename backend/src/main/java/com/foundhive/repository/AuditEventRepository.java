package com.foundhive.repository;

import java.util.UUID;

import com.foundhive.model.AuditEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

/**
 * Extends the plain {@link Repository}, not {@code JpaRepository}, on purpose: we only list the
 * methods we need. There is no {@code delete} and no {@code saveAll}, so nobody can quietly edit
 * the log from Java.
 */
public interface AuditEventRepository extends Repository<AuditEvent, UUID> {

    AuditEvent save(AuditEvent event);

    Page<AuditEvent> findByInstitutionId(UUID institutionId, Pageable pageable);
}
