package com.foundhive.repository;

import java.util.Optional;
import java.util.UUID;

import com.foundhive.model.Institution;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstitutionRepository extends JpaRepository<Institution, UUID> {

    Optional<Institution> findBySlug(String slug);

    boolean existsBySlug(String slug);
}
