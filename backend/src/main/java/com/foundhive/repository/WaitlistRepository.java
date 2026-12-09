package com.foundhive.repository;

import java.util.UUID;

import com.foundhive.model.WaitlistSignup;
import org.springframework.data.jpa.repository.JpaRepository;

/** The waitlist isn't tied to one institution, so there's no tenant filter here. */
public interface WaitlistRepository extends JpaRepository<WaitlistSignup, UUID> {

    boolean existsByEmail(String email);

    long countByEmail(String email);
}
