package com.foundhive.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.foundhive.model.PushToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Lesson 18. Push tokens aren't tied to one institution, so there's no tenant filter here. */
public interface PushTokenRepository extends JpaRepository<PushToken, UUID> {

    Optional<PushToken> findByToken(String token);

    List<PushToken> findByClaimantId(UUID claimantId);

    List<PushToken> findByUserIdIn(Collection<UUID> userIds);

    /**
     * REQUIRES_NEW, like the matching in lesson 11: this is called after another transaction has
     * committed. Joining that finished transaction would mean our delete is never saved.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    @Modifying
    @Query("delete from PushToken p where p.token in :tokens")
    int deleteByTokenIn(@Param("tokens") Collection<String> tokens);

    @Modifying
    @Query("delete from PushToken p where p.token = :token and (p.userId = :ownerId or p.claimantId = :ownerId)")
    int deleteMine(@Param("token") String token, @Param("ownerId") UUID ownerId);
}
