package com.foundhive.repository;

import java.util.Optional;
import java.util.UUID;

import com.foundhive.model.Claimant;
import org.springframework.data.jpa.repository.JpaRepository;

/** Lesson 11. */
public interface ClaimantRepository extends JpaRepository<Claimant, UUID> {

    Optional<Claimant> findByEmail(String email);
}
