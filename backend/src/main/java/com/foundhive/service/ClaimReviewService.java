package com.foundhive.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.foundhive.config.ClaimProperties;
import com.foundhive.dto.ClaimDetailResponse;
import com.foundhive.dto.ClaimSummaryResponse;
import com.foundhive.dto.DecisionRequest;
import com.foundhive.dto.ItemResponse;
import com.foundhive.dto.PageResponse;
import com.foundhive.dto.PickupRequest;
import com.foundhive.dto.StaffLostReportResponse;
import com.foundhive.event.ClaimChanged;
import com.foundhive.event.ClaimDecided;
import com.foundhive.exception.BadRequestException;
import com.foundhive.exception.ConflictException;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.AuditAction;
import com.foundhive.model.Claim;
import com.foundhive.model.ClaimStatus;
import com.foundhive.model.Claimant;
import com.foundhive.model.Item;
import com.foundhive.model.ItemCategory;
import com.foundhive.model.ItemStatus;
import com.foundhive.repository.ClaimRepository;
import com.foundhive.repository.ClaimantRepository;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.repository.ItemRepository;
import com.foundhive.repository.LostReportRepository;
import com.foundhive.repository.UserRepository;
import com.foundhive.security.CurrentUser;
import com.foundhive.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lesson 12: claims, from the staff side. Look at the evidence, decide, hand the item over.
 *
 * <p>The app never decides on its own. It gathers the evidence; a person, who can see the private
 * details and the claimant's face at the desk, decides.
 */
@Service
public class ClaimReviewService {

    private static final Set<ClaimStatus> OPEN = Set.of(ClaimStatus.SUBMITTED, ClaimStatus.APPROVED);

    private final ClaimRepository claims;
    private final ItemRepository items;
    private final ItemService itemService;
    private final ClaimService claimService;
    private final ClaimantRepository claimants;
    private final LostReportRepository lostReports;
    private final UserRepository users;
    private final InstitutionRepository institutions;
    private final CurrentUser currentUser;
    private final ClaimProperties properties;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ClaimReviewService(ClaimRepository claims, ItemRepository items, ItemService itemService,
            ClaimService claimService, ClaimantRepository claimants, LostReportRepository lostReports,
            UserRepository users, InstitutionRepository institutions, CurrentUser currentUser,
            ClaimProperties properties, ApplicationEventPublisher events, Clock clock) {
        this.claims = claims;
        this.items = items;
        this.itemService = itemService;
        this.claimService = claimService;
        this.claimants = claimants;
        this.lostReports = lostReports;
        this.users = users;
        this.institutions = institutions;
        this.currentUser = currentUser;
        this.properties = properties;
        this.events = events;
        this.clock = clock;
    }

    /** The list: waiting claims first (oldest first: first come, first served). */
    @Transactional(readOnly = true)
    public PageResponse<ClaimSummaryResponse> list(ClaimStatus status, int page, int size) {
        Set<ClaimStatus> statuses = status == null ? OPEN : Set.of(status);
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "createdAt"));
        Page<Claim> found = claims.findByInstitutionIdAndStatusIn(TenantContext.get(), statuses, pageable);

        // Lesson 19: fetch the emails and the "contested" counts for the WHOLE page at once. Asking
        // for them claim by claim was 1 + 2 x 20 = 41 queries for a page of 20 (the "N+1 problem").
        // Now it is 3, however long the page.
        Set<UUID> claimantIds = found.stream().map(Claim::getClaimantId).collect(Collectors.toSet());
        Map<UUID, String> emails = claimants.findAllById(claimantIds).stream()
                .collect(Collectors.toMap(Claimant::getId, Claimant::getEmail));
        Set<UUID> itemIds = found.stream().map(Claim::getItemId).collect(Collectors.toSet());
        Map<UUID, Long> openPerItem = itemIds.isEmpty() ? Map.of() : claims.countByItem(itemIds, OPEN).stream()
                .collect(Collectors.toMap(ClaimRepository.OpenClaimCount::getItemId,
                        ClaimRepository.OpenClaimCount::getOpen));

        return PageResponse.from(found, claim -> {
            long open = openPerItem.getOrDefault(claim.getItemId(), 0L);
            long others = claim.getStatus().isOpen() ? open - 1 : open;
            return new ClaimSummaryResponse(claim.getId(), claim.getItemId(), claim.getItemName(),
                    emails.get(claim.getClaimantId()), claim.getFullName(), claim.getStatus(), others > 0,
                    claim.getCreatedAt(), claim.getVersion());
        });
    }

    /** One claim with all the evidence. */
    @Transactional(readOnly = true)
    public ClaimDetailResponse get(UUID id) {
        Claim claim = find(id);
        ItemResponse item = itemService.get(claim.getItemId());
        Instant itemAdded = items.findById(claim.getItemId()).map(Item::getCreatedAt).orElse(Instant.MAX);
        ItemCategory category = items.findById(claim.getItemId())
                .map(found -> ItemCategory.valueOf(found.getCategoryCode())).orElse(null);
        String email = emailOf(claim);
        List<StaffLostReportResponse> earlierReports = lostReports
                .findByClaimantIdOrderByCreatedAtDesc(claim.getClaimantId()).stream()
                .filter(report -> report.getInstitutionId().equals(TenantContext.get()))
                .filter(report -> report.getCategory() == category)
                .filter(report -> report.getCreatedAt().isBefore(itemAdded))
                .map(report -> StaffLostReportResponse.from(report, email))
                .toList();
        long rejections = claims.countByInstitutionIdAndClaimantIdAndStatus(TenantContext.get(),
                claim.getClaimantId(), ClaimStatus.REJECTED);
        return new ClaimDetailResponse(claim.getId(), claim.getVersion(), claim.getStatus(), email,
                claim.getFullName(), claim.getPhone(), claim.getDescription(), claim.getDateLost(),
                claim.getWhereLost(), claim.getCreatedAt(), item, otherOpenClaims(claim), earlierReports, rejections,
                claim.getDecisionReason(), claim.getPickupBy(), claim.getCollectedAt());
    }

    /**
     * Yes, it's theirs. The item is put aside for them, and everyone else claiming it is told no.
     */
    @Transactional
    public ClaimDetailResponse approve(UUID id, DecisionRequest request) {
        Claim claim = findAtVersion(id, request.version());
        Item item = items.findById(claim.getItemId()).orElseThrow(() -> new NotFoundException("Item not found"));
        Instant now = Instant.now(clock);
        UUID staffId = currentUser.id();
        try {
            claim.approve(staffId, now, now.plus(properties.pickupTime()));
            item.markClaimed(now, "Claim approved");
        } catch (IllegalStateException e) {
            throw new ConflictException(e.getMessage());
        }
        String institutionName = institutionName();
        for (Claim other : claims.findByInstitutionIdAndItemIdAndStatusIn(TenantContext.get(), item.getId(),
                Set.of(ClaimStatus.SUBMITTED))) {
            if (!other.getId().equals(claim.getId())) {
                other.reject(staffId, now, "Another claim for this item was approved.");
                announce(other, AuditAction.CLAIM_REJECTED, institutionName,
                        "Rejected a claim for \"" + item.getName() + "\": another claim was approved");
            }
        }
        try {
            claims.flush();
            items.flush();
        } catch (DataIntegrityViolationException e) {
            // The partial unique index: someone approved another claim for this item a moment ago.
            throw new ConflictException("Another claim for this item was just approved. Reload and check.");
        }
        announce(claim, AuditAction.CLAIM_APPROVED, institutionName,
                "Approved a claim for \"" + item.getName() + "\"");
        return get(id);
    }

    /** No. The reason is required, and the claimant will read it. */
    @Transactional
    public ClaimDetailResponse reject(UUID id, DecisionRequest request) {
        if (request.reason() == null || request.reason().isBlank()) {
            throw new BadRequestException("Give a reason. The person will read it, so be kind and clear.");
        }
        Claim claim = findAtVersion(id, request.version());
        try {
            claim.reject(currentUser.id(), Instant.now(clock), request.reason().strip());
        } catch (IllegalStateException e) {
            throw new ConflictException(e.getMessage());
        }
        claims.flush();
        announce(claim, AuditAction.CLAIM_REJECTED, institutionName(),
                "Rejected a claim for \"" + claim.getItemName() + "\"");
        return get(id);
    }

    /**
     * At the desk: the claimant shows their pickup code, staff check their photo ID, and the item goes home.
     */
    @Transactional
    public ClaimDetailResponse handOver(PickupRequest request) {
        if (!Boolean.TRUE.equals(request.idChecked())) {
            throw new BadRequestException("Check their photo ID first, and that the name matches the claim.");
        }
        Claim claim = claims.findByInstitutionIdAndPickupCodeHash(TenantContext.get(),
                        claimService.pickupHash(request.code()))
                .orElseThrow(() -> new NotFoundException("That pickup code isn't valid here. "
                        + "Ask them to make a new one in the app."));
        Item item = items.findById(claim.getItemId()).orElseThrow(() -> new NotFoundException("Item not found"));
        Instant now = Instant.now(clock);
        String staffName = users.findById(currentUser.id()).map(user -> user.getDisplayName()).orElse("staff");
        try {
            claim.collected(currentUser.id(), now);
            item.close(ItemStatus.RETURNED, now, "Collected by " + claim.getFullName() + ". ID checked by "
                    + staffName + ".");
        } catch (IllegalStateException e) {
            throw new ConflictException(e.getMessage());
        }
        claims.flush();
        items.flush();
        events.publishEvent(new ClaimChanged(TenantContext.get(), currentUser.id(), claim.getId(),
                AuditAction.ITEM_COLLECTED, "Handed over \"" + item.getName() + "\"; photo ID checked"));
        return get(claim.getId());
    }

    private void announce(Claim claim, AuditAction action, String institutionName, String details) {
        events.publishEvent(new ClaimChanged(TenantContext.get(), currentUser.id(), claim.getId(), action, details));
        boolean approved = action == AuditAction.CLAIM_APPROVED;
        events.publishEvent(new ClaimDecided(emailOf(claim), institutionName, claim.getItemName(), approved,
                approved ? claim.getPickupBy() : null, approved ? null : claim.getDecisionReason()));
    }

    private int otherOpenClaims(Claim claim) {
        return (int) claims.findByInstitutionIdAndItemIdAndStatusIn(TenantContext.get(), claim.getItemId(), OPEN)
                .stream().filter(other -> !other.getId().equals(claim.getId())).count();
    }

    private String emailOf(Claim claim) {
        return claimants.findById(claim.getClaimantId()).map(Claimant::getEmail).orElse(null);
    }

    private String institutionName() {
        return institutions.findById(TenantContext.get()).orElseThrow().getName();
    }

    private Claim find(UUID id) {
        return claims.findByIdAndInstitutionId(id, TenantContext.get())
                .orElseThrow(() -> new NotFoundException("Claim not found"));
    }

    private Claim findAtVersion(UUID id, long version) {
        Claim claim = find(id);
        if (claim.getVersion() != version) {
            throw new ConflictException("This claim was changed by someone else. Reload it and try again.");
        }
        return claim;
    }
}
