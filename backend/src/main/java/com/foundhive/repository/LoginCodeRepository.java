package com.foundhive.repository;

import java.util.Optional;
import java.util.UUID;

import com.foundhive.model.LoginCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Lesson 11. */
public interface LoginCodeRepository extends JpaRepository<LoginCode, UUID> {

    /** The newest code sent to this address. Older ones were deleted when it was made. */
    Optional<LoginCode> findFirstByEmailOrderByCreatedAtDesc(String email);

    /** Asking for a new code cancels the old ones: only the newest code in your inbox works. */
    @Modifying
    @Query("delete from LoginCode c where c.email = :email and c.usedAt is null")
    void deleteUnusedFor(@Param("email") String email);
}
