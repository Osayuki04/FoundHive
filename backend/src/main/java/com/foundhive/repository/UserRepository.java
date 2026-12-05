package com.foundhive.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.foundhive.model.AppUser;
import com.foundhive.model.Role;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Users are <b>not</b> filtered by Hibernate automatically (see {@link AppUser}), so every method
 * that works inside one institution takes the institution id and filters by it.
 */
public interface UserRepository extends JpaRepository<AppUser, UUID> {

    /** Used by login only: at that moment we don't know the institution yet. */
    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<AppUser> findByIdAndInstitutionId(UUID id, UUID institutionId);

    List<AppUser> findByInstitutionIdOrderByDisplayNameAsc(UUID institutionId);

    long countByInstitutionIdAndRoleAndDisabledAtIsNull(UUID institutionId, Role role);
}
