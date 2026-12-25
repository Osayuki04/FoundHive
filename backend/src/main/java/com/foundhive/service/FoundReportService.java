package com.foundhive.service;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import com.foundhive.dto.CloseFoundReportRequest;
import com.foundhive.dto.FoundReportRequest;
import com.foundhive.dto.FoundReportResponse;
import com.foundhive.dto.PageResponse;
import com.foundhive.exception.BadRequestException;
import com.foundhive.exception.ConflictException;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Claimant;
import com.foundhive.model.FoundReport;
import com.foundhive.model.FoundReportStatus;
import com.foundhive.repository.ClaimantRepository;
import com.foundhive.repository.FoundReportRepository;
import com.foundhive.security.CurrentUser;
import com.foundhive.tenant.TenantContext;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * "I found something here": the public files it, staff log it as an item or dismiss it.
 */
@Service
public class FoundReportService {

    static final int MAX_OPEN_REPORTS = 10;

    private final FoundReportRepository reports;
    private final ClaimantRepository claimants;
    private final CurrentUser currentUser;
    private final Clock clock;

    public FoundReportService(FoundReportRepository reports, ClaimantRepository claimants, CurrentUser currentUser,
            Clock clock) {
        this.reports = reports;
        this.claimants = claimants;
        this.currentUser = currentUser;
        this.clock = clock;
    }

    /** Files a report in the box picked by the QR code. */
    @Transactional
    public FoundReportResponse file(FoundReportRequest request) {
        UUID institution = TenantContext.get();
        UUID me = currentUser.claimantId();
        if (reports.countByInstitutionIdAndClaimantIdAndStatus(institution, me, FoundReportStatus.OPEN)
                >= MAX_OPEN_REPORTS) {
            throw new ConflictException("You have " + MAX_OPEN_REPORTS + " reports waiting here already. "
                    + "Staff will get to them soon.");
        }
        String where = request.whereFound() == null || request.whereFound().isBlank()
                ? null : request.whereFound().strip();
        FoundReport report = reports.save(new FoundReport(institution, me, request.category(),
                request.description().strip(), request.dateFound(), where, request.handedIn()));
        return FoundReportResponse.from(report, null);
    }

    /** Staff: this institution's reports in one status (OPEN by default), newest first. */
    @Transactional(readOnly = true)
    public PageResponse<FoundReportResponse> forStaff(FoundReportStatus status, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(
                reports.findByInstitutionIdAndStatus(TenantContext.get(), status, pageable),
                report -> FoundReportResponse.from(report, emailOf(report)));
    }

    /** Staff: LOGGED (it's in the box now) or DISMISSED. 404 if it belongs to another institution. */
    @Transactional
    public FoundReportResponse close(UUID id, CloseFoundReportRequest request) {
        FoundReport report = reports.findByIdAndInstitutionId(id, TenantContext.get())
                .orElseThrow(() -> new NotFoundException("Report not found"));
        try {
            report.close(request.outcome(), Instant.now(clock));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        } catch (IllegalStateException e) {
            throw new ConflictException(e.getMessage());
        }
        return FoundReportResponse.from(report, emailOf(report));
    }

    private String emailOf(FoundReport report) {
        if (report.getClaimantId() == null) {
            return null;
        }
        return claimants.findById(report.getClaimantId()).map(Claimant::getEmail).orElse(null);
    }
}
