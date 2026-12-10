package com.foundhive.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.foundhive.model.ItemCategory;
import com.foundhive.model.LostReport;
import com.foundhive.model.LostReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Lesson 11. Not filtered automatically (no {@code @TenantId}): every method names the institution
 * or the claimant it's for. Never add a method that doesn't.
 */
public interface LostReportRepository extends JpaRepository<LostReport, UUID> {

    /** Staff: one institution's reports. */
    Page<LostReport> findByInstitutionIdAndStatus(UUID institutionId, LostReportStatus status, Pageable pageable);

    /** A claimant's own reports, in every institution. */
    List<LostReport> findByClaimantIdOrderByCreatedAtDesc(UUID claimantId);

    /** Lesson 13: how many open reports this person has here. */
    long countByInstitutionIdAndClaimantIdAndStatus(UUID institutionId, UUID claimantId, LostReportStatus status);

    Optional<LostReport> findByIdAndClaimantId(UUID id, UUID claimantId);

    /** For matching a newly found item: open reports in this institution and category, lost in this window. */
    List<LostReport> findByInstitutionIdAndStatusAndCategoryAndDateLostBetween(UUID institutionId,
            LostReportStatus status, ItemCategory category, LocalDate from, LocalDate to);

    /**
     * Remembers "we told this report about this item" in the {@code report_matches} table.
     * {@code ON CONFLICT DO NOTHING}: if the pair is already there, skip it quietly.
     *
     * @return 1 if this is a new match (send the email), 0 if we've seen it before (don't)
     */
    @Modifying
    @Query(value = "INSERT INTO report_matches (report_id, item_id) VALUES (:reportId, :itemId) ON CONFLICT DO NOTHING",
            nativeQuery = true)
    int rememberMatch(@Param("reportId") UUID reportId, @Param("itemId") UUID itemId);
}
