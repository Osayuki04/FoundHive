package com.foundhive.service;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.foundhive.dto.FoundReportResponse;
import com.foundhive.dto.LostReportResponse;
import com.foundhive.dto.MyDataResponse;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Claim;
import com.foundhive.model.Claimant;
import com.foundhive.model.Institution;
import com.foundhive.repository.ClaimRepository;
import com.foundhive.repository.ClaimantRepository;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.repository.FoundReportRepository;
import com.foundhive.repository.LostReportRepository;
import com.foundhive.repository.PushTokenRepository;
import com.foundhive.security.CurrentUser;
import com.foundhive.tenant.TenantContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Lesson 21: a member of the public's two privacy rights (UK GDPR):
 * <ul>
 *   <li><b>access</b>: "show me everything you hold about me" ({@link #export()})</li>
 *   <li><b>erasure</b>: "delete my account" ({@link #deleteMe()})</li>
 * </ul>
 */
@Service
public class ClaimantDataService {

    private final CurrentUser currentUser;
    private final ClaimantRepository claimants;
    private final ClaimRepository claims;
    private final LostReportRepository lostReports;
    private final FoundReportRepository foundReports;
    private final PushTokenRepository pushTokens;
    private final InstitutionRepository institutions;
    private final ClaimantWithdrawals withdrawals;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public ClaimantDataService(CurrentUser currentUser, ClaimantRepository claimants, ClaimRepository claims,
            LostReportRepository lostReports, FoundReportRepository foundReports, PushTokenRepository pushTokens, InstitutionRepository institutions,
            ClaimantWithdrawals withdrawals, JdbcTemplate jdbc, TransactionTemplate transaction, Clock clock) {
        this.currentUser = currentUser;
        this.claimants = claimants;
        this.claims = claims;
        this.lostReports = lostReports;
        this.foundReports = foundReports;
        this.pushTokens = pushTokens;
        this.institutions = institutions;
        this.withdrawals = withdrawals;
        this.jdbc = jdbc;
        this.transaction = transaction;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public MyDataResponse export() {
        Claimant me = claimants.findById(currentUser.claimantId())
                .orElseThrow(() -> new NotFoundException("Account not found"));
        Map<UUID, String> institutionNames = new LinkedHashMap<>();
        List<MyDataResponse.ClaimData> myClaims = claims.findByClaimantIdOrderByCreatedAtDesc(me.getId()).stream()
                .map(claim -> new MyDataResponse.ClaimData(claim.getId(),
                        institutionNames.computeIfAbsent(claim.getInstitutionId(),
                                id -> institutions.findById(id).map(Institution::getName).orElse(null)),
                        claim.getItemName(), claim.getStatus(), claim.getFullName(), claim.getPhone(),
                        claim.getDescription(), claim.getDateLost(), claim.getWhereLost(), claim.getDecisionReason(),
                        claim.getCreatedAt(), claim.getPickupBy(), claim.getCollectedAt(), claim.getRedactedAt()))
                .toList();
        List<LostReportResponse> myReports = lostReports.findByClaimantIdOrderByCreatedAtDesc(me.getId()).stream()
                .map(report -> LostReportResponse.from(report, List.of()))
                .toList();
        List<FoundReportResponse> myFound = foundReports.findByClaimantIdOrderByCreatedAtDesc(me.getId()).stream()
                .map(report -> FoundReportResponse.from(report, null))
                .toList();
        return new MyDataResponse(me.getEmail(), me.getCreatedAt(), me.getLastLoginAt(), myClaims, myReports, myFound,
                pushTokens.findByClaimantId(me.getId()).size());
    }

    /**
     * Deletes everything that identifies this person. Three steps:
     * <ol>
     *   <li>Withdraw open claims, institution by institution, the normal way (items go back in the box,
     *       staff see it in the audit log).</li>
     *   <li>In one transaction: wipe the answers on every claim, delete lost reports, phones, sign-ins
     *       and codes, and replace the email address with a made-up one.</li>
     *   <li>Keep the nameless row: old claims still point at it, and staff's records still add up.</li>
     * </ol>
     *
     * <p>Step 2 uses plain SQL on purpose: it crosses institutions (one person, many boxes), and the
     * tenant filter (lesson 4) exists to stop exactly that. Writing it as SQL makes the exception
     * visible, here, in one place.
     */
    public void deleteMe() {
        UUID me = currentUser.claimantId();
        String email = claimants.findById(me).map(Claimant::getEmail)
                .orElseThrow(() -> new NotFoundException("Account not found"));

        // Step 1
        Map<UUID, List<UUID>> openByInstitution = new LinkedHashMap<>();
        for (Claim claim : claims.findByClaimantIdOrderByCreatedAtDesc(me)) {
            if (claim.getStatus().isOpen()) {
                openByInstitution.computeIfAbsent(claim.getInstitutionId(), key -> new java.util.ArrayList<>())
                        .add(claim.getId());
            }
        }
        openByInstitution.forEach((institutionId, claimIds) -> {
            TenantContext.set(institutionId);
            try {
                withdrawals.withdrawAll(institutionId, claimIds);
            } finally {
                TenantContext.clear();
            }
        });

        // Step 2
        Instant now = Instant.now(clock);
        java.sql.Timestamp at = java.sql.Timestamp.from(now);
        transaction.executeWithoutResult(status -> {
            jdbc.update("""
                    update claims set full_name = null, phone = null, description = null, where_lost = null,
                                      date_lost = null, redacted_at = ?
                     where claimant_id = ? and redacted_at is null
                    """, at, me);
            jdbc.update("delete from report_matches where report_id in (select id from lost_reports where claimant_id = ?)", me);
            jdbc.update("delete from lost_reports where claimant_id = ?", me);
            // A found report is about a thing, not the person: keep it for staff, forget who sent it.
            jdbc.update("update found_reports set claimant_id = null where claimant_id = ?", me);
            jdbc.update("delete from push_tokens where claimant_id = ?", me);
            jdbc.update("delete from refresh_tokens where claimant_id = ?", me);
            jdbc.update("delete from login_codes where email = ?", email);
            // Step 3: ".invalid" is a web ending reserved so that it can never be a real address.
            jdbc.update("""
                    update claimants set email = ?, last_login_at = null, deleted_at = ?, version = version + 1
                     where id = ?
                    """, "deleted-" + me + "@deleted.invalid", at, me);
        });
    }
}
