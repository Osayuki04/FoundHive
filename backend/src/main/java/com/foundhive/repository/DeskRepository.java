package com.foundhive.repository;

import java.util.List;
import java.util.UUID;

import com.foundhive.model.Desk;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Desks of the current institution. Every query here is filtered by {@code institution_id}
 * automatically, because {@link Desk} has a {@code @TenantId} field.
 */
public interface DeskRepository extends JpaRepository<Desk, UUID> {

    /**
     * All desks, A to Z. Spring Data writes the SQL from the method name.
     */
    List<Desk> findAllByOrderByNameAsc();
}
