package com.foundhive.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.foundhive.dto.LostReportRequest;
import com.foundhive.dto.LostReportResponse;
import com.foundhive.dto.PageResponse;
import com.foundhive.dto.PublicItemResponse;
import com.foundhive.dto.StaffLostReportResponse;
import com.foundhive.exception.ConflictException;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Claimant;
import com.foundhive.model.LostReport;
import com.foundhive.model.LostReportStatus;
import com.foundhive.repository.ClaimantRepository;
import com.foundhive.repository.LostReportRepository;
import com.foundhive.security.CurrentUser;
import com.foundhive.tenant.TenantContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lesson 11: "I lost something here."
 */
@Service
public class LostReportService {

    static final int MAX_OPEN_REPORTS = 10;

    private final LostReportRepository reports;
    private final ClaimantRepository claimants;
    private final MatchingService matching;
    private final PhotoLinks photoLinks;
    private final CurrentUser currentUser;
    private final Clock clock;

    public LostReportService(LostReportRepository reports, ClaimantRepository claimants, MatchingService matching,
            PhotoLinks photoLinks, CurrentUser currentUser, Clock clock) {
        this.reports = reports;
        this.claimants = claimants;
        this.matching = matching;
        this.photoLinks = photoLinks;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    /**
     * Files a report in the box picked by the QR code, and answers with anything already in the box
     * that looks like it.
     */
    @Transactional
    public LostReportResponse file(LostReportRequest request) {
        // Lesson 13: 10 open reports at one place is plenty; more is someone fishing for matches.
        if (reports.countByInstitutionIdAndClaimantIdAndStatus(TenantContext.get(), currentUser.claimantId(),
                LostReportStatus.OPEN) >= MAX_OPEN_REPORTS) {
            throw new ConflictException("You have " + MAX_OPEN_REPORTS + " open reports here. Close one you no "
                    + "longer need first.");
        }
        LostReport report = reports.save(new LostReport(TenantContext.get(), currentUser.claimantId(),
                request.category(), request.description().strip(), request.dateLost(),
                request.whereLost() == null || request.whereLost().isBlank() ? null : request.whereLost().strip()));
        List<PublicItemResponse> possible = matching.itemsLike(report).stream()
                .map(item -> PublicItemResponse.from(item, item.isPhotoPublic() ? photoLinks.linkFor(item) : null))
                .toList();
        return LostReportResponse.from(report, possible);
    }

    /** The logged-in person's own reports, in every institution. */
    @Transactional(readOnly = true)
    public List<LostReportResponse> mine() {
        return reports.findByClaimantIdOrderByCreatedAtDesc(currentUser.claimantId()).stream()
                .map(report -> LostReportResponse.from(report, List.of()))
                .toList();
    }

    /** "I found it" or "I give up": no more emails about it. 404 if it isn't yours. */
    @Transactional
    public LostReportResponse close(UUID id) {
        LostReport report = reports.findByIdAndClaimantId(id, currentUser.claimantId())
                .orElseThrow(() -> new NotFoundException("Report not found"));
        report.close(Instant.now(clock));
        return LostReportResponse.from(report, List.of());
    }

    /** Staff: this institution's open reports, newest first. Filtered by hand (lesson 7). */
    @Transactional(readOnly = true)
    public PageResponse<StaffLostReportResponse> openForStaff(int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(
                reports.findByInstitutionIdAndStatus(TenantContext.get(), LostReportStatus.OPEN, pageable),
                report -> StaffLostReportResponse.from(report,
                        claimants.findById(report.getClaimantId()).map(Claimant::getEmail).orElse(null)));
    }
}
