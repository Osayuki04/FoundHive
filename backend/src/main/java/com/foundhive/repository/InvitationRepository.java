package com.foundhive.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.foundhive.model.Invitation;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Like {@link UserRepository}, not filtered automatically: methods take the institution id.
 */
public interface InvitationRepository extends JpaRepository<Invitation, UUID> {

    /** Used when someone accepts: they aren't logged in, so we only have the code. */
    Optional<Invitation> findByTokenHash(String tokenHash);

    List<Invitation> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);

    List<Invitation> findByInstitutionIdAndEmail(UUID institutionId, String email);
}
