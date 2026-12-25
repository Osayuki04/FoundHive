package com.foundhive.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.foundhive.model.FoundReport;
import com.foundhive.model.FoundReportStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Not filtered automatically (no {@code @TenantId}): every method names the institution or the
 * claimant it's for. Never add a method that doesn't.
 */
public interface FoundReportRepository extends JpaRepository<FoundReport, UUID> {

    /** Staff: one institution's reports in one status. */
    Page<FoundReport> findByInstitutionIdAndStatus(UUID institutionId, FoundReportStatus status, Pageable pageable);

    /** Staff: one report, only if it's theirs. */
    Optional<FoundReport> findByIdAndInstitutionId(UUID id, UUID institutionId);

    /** A person's own reports, in every institution (for "my data"). */
    List<FoundReport> findByClaimantIdOrderByCreatedAtDesc(UUID claimantId);

    /** How many open reports this person has here: stops someone flooding a small café's list. */
    long countByInstitutionIdAndClaimantIdAndStatus(UUID institutionId, UUID claimantId, FoundReportStatus status);
}
