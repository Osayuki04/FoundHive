package com.foundhive.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.foundhive.model.Claim;
import com.foundhive.model.ClaimStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Lesson 12. Filtered by hand (no {@code @TenantId}): every staff method names the institution, every
 * claimant method names the claimant. The two nightly-job methods cross institutions on purpose.
 */
public interface ClaimRepository extends JpaRepository<Claim, UUID> {

    // ---- staff ----

    Page<Claim> findByInstitutionIdAndStatusIn(UUID institutionId, Collection<ClaimStatus> statuses,
            Pageable pageable);

    Optional<Claim> findByIdAndInstitutionId(UUID id, UUID institutionId);

    /** Lesson 19: how many open claims each item has, for a whole page of items in ONE query. */
    @Query("""
            select c.itemId as itemId, count(c) as open
              from Claim c
             where c.itemId in :itemIds and c.status in :statuses
             group by c.itemId
            """)
    List<OpenClaimCount> countByItem(@Param("itemIds") Collection<UUID> itemIds,
            @Param("statuses") Collection<ClaimStatus> statuses);

    /** One row of {@link #countByItem}. Spring fills it in from the "as itemId" and "as open" names. */
    interface OpenClaimCount {
        UUID getItemId();

        long getOpen();
    }

    List<Claim> findByInstitutionIdAndItemIdAndStatusIn(UUID institutionId, UUID itemId,
            Collection<ClaimStatus> statuses);

    boolean existsByInstitutionIdAndItemIdAndStatusIn(UUID institutionId, UUID itemId,
            Collection<ClaimStatus> statuses);

    Optional<Claim> findByInstitutionIdAndPickupCodeHash(UUID institutionId, String pickupCodeHash);

    long countByInstitutionIdAndClaimantIdAndStatus(UUID institutionId, UUID claimantId, ClaimStatus status);

    // ---- claimants ----

    /** Lesson 13: how many claims this person has waiting here. */
    long countByInstitutionIdAndClaimantIdAndStatusIn(UUID institutionId, UUID claimantId,
            Collection<ClaimStatus> statuses);

    /** Lesson 13: this person's rejections here since a moment, oldest first. */
    List<Claim> findByInstitutionIdAndClaimantIdAndStatusAndDecidedAtAfterOrderByDecidedAtAsc(UUID institutionId,
            UUID claimantId, ClaimStatus status, Instant since);

    List<Claim> findByClaimantIdOrderByCreatedAtDesc(UUID claimantId);

    Optional<Claim> findByIdAndClaimantId(UUID id, UUID claimantId);

    boolean existsByItemIdAndClaimantId(UUID itemId, UUID claimantId);

    // ---- nightly job ----

    /** Approved claims nobody collected in time, in every institution. */
    List<Claim> findByStatusAndPickupByBefore(ClaimStatus status, Instant now);

    /** Forget the personal answers of claims that ended long ago, in every institution. */
    @Modifying
    @Query("""
            update Claim c
               set c.fullName = null, c.phone = null, c.description = null, c.whereLost = null,
                   c.dateLost = null, c.redactedAt = :now
             where c.closedAt < :cutoff and c.redactedAt is null
            """)
    int redactClosedBefore(@Param("cutoff") Instant cutoff, @Param("now") Instant now);
}
