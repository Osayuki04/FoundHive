package com.foundhive.repository;

import java.util.Optional;
import java.util.UUID;

import com.foundhive.model.EmailVerification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailVerificationRepository extends JpaRepository<EmailVerification, UUID> {

    Optional<EmailVerification> findByTokenHash(String tokenHash);
}
