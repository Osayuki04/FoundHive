package com.foundhive.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.foundhive.config.SecurityProperties;
import com.foundhive.dto.ClaimRequest;
import com.foundhive.dto.MyClaimResponse;
import com.foundhive.dto.PickupCodeResponse;
import com.foundhive.event.ClaimChanged;
import com.foundhive.exception.ConflictException;
import com.foundhive.exception.NotFoundException;
import com.foundhive.exception.TooManyRequestsException;
import com.foundhive.model.AuditAction;
import com.foundhive.model.Claim;
import com.foundhive.model.ClaimStatus;
import com.foundhive.model.Institution;
import com.foundhive.model.Item;
import com.foundhive.model.ItemStatus;
import com.foundhive.repository.ClaimRepository;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.repository.ItemRepository;
import com.foundhive.security.CurrentUser;
import com.foundhive.security.SecureTokens;
import com.foundhive.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lesson 12: claims, from the claimant's side. Every address goes through the box
 * ({@code /public/boxes/{code}/...}), so {@code PublicBoxInterceptor} has picked the institution and
 * the item rules ({@code @TenantId}) work as usual.
 */
@Service
public class ClaimService {

    private static final Set<ItemStatus> IN_THE_BOX = Set.of(ItemStatus.HELD, ItemStatus.OVERDUE);

    /** Lesson 13: nobody needs more than 3 claims waiting at one place at once. */
    static final int MAX_OPEN_CLAIMS = 3;

    /** Lesson 13: 2 rejections within 30 days means a 30-day pause at that institution. */
    static final int REJECTIONS_BEFORE_PAUSE = 2;
    static final Duration PAUSE = Duration.ofDays(30);

    private final ClaimRepository claims;
    private final ItemRepository items;
    private final InstitutionRepository institutions;
    private final CurrentUser currentUser;
    private final SecurityProperties securityProperties;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ClaimService(ClaimRepository claims, ItemRepository items, InstitutionRepository institutions,
            CurrentUser currentUser, SecurityProperties securityProperties,
            ApplicationEventPublisher events, Clock clock) {
        this.claims = claims;
        this.items = items;
        this.institutions = institutions;
        this.currentUser = currentUser;
        this.securityProperties = securityProperties;
        this.events = events;
        this.clock = clock;
    }

    /** "This is mine." */
    @Transactional
    public MyClaimResponse submit(UUID itemId, ClaimRequest request) {
        UUID claimantId = currentUser.claimantId();
        Item item = items.findById(itemId)
                .filter(found -> IN_THE_BOX.contains(found.getStatus()))
                .orElseThrow(() -> new NotFoundException("Item not found"));
        if (claims.existsByItemIdAndClaimantId(itemId, claimantId)) {
            throw new ConflictException("You've already claimed this item.");
        }
        checkClaimLimits(claimantId);
        Claim claim = new Claim(TenantContext.get(), itemId, item.getName(), claimantId, request.fullName().strip(),
                blankToNull(request.phone()), request.description().strip(), request.dateLost(),
                blankToNull(request.whereLost()));
        try {
            claims.saveAndFlush(claim);
        } catch (DataIntegrityViolationException e) {
            // Two taps on "Submit" at once: the database's UNIQUE rule caught the second one.
            throw new ConflictException("You've already claimed this item.");
        }
        events.publishEvent(new ClaimChanged(TenantContext.get(), null, claim.getId(), AuditAction.CLAIM_SUBMITTED,
                "A member of the public claimed \"" + item.getName() + "\""));
        return toResponse(claim);
    }

    /**
     * Lesson 13: rules against "claim everything and see what sticks".
     *
     * <p>409 for too many open claims (it's a state you can change: withdraw one). 429 for the pause
     * after rejections (it's about time: Retry-After says when).
     */
    private void checkClaimLimits(UUID claimantId) {
        UUID institutionId = TenantContext.get();
        long open = claims.countByInstitutionIdAndClaimantIdAndStatusIn(institutionId, claimantId,
                Set.of(ClaimStatus.SUBMITTED, ClaimStatus.APPROVED));
        if (open >= MAX_OPEN_CLAIMS) {
            throw new ConflictException("You already have " + MAX_OPEN_CLAIMS
                    + " claims waiting here. Wait for a decision, or withdraw one.");
        }
        Instant now = Instant.now(clock);
        List<Claim> rejections = claims.findByInstitutionIdAndClaimantIdAndStatusAndDecidedAtAfterOrderByDecidedAtAsc(
                institutionId, claimantId, ClaimStatus.REJECTED, now.minus(PAUSE));
        if (rejections.size() >= REJECTIONS_BEFORE_PAUSE) {
            // The pause ends 30 days after the rejection that started it.
            Instant pauseEnds = rejections.get(rejections.size() - REJECTIONS_BEFORE_PAUSE).getDecidedAt().plus(PAUSE);
            throw new TooManyRequestsException("Two of your claims here were turned down recently, so new claims "
                    + "are paused until " + pauseEnds.atZone(ZoneId.of("Europe/London")).toLocalDate()
                    + ". If something here is yours, please speak to the staff at the desk.",
                    Duration.between(now, pauseEnds).toSeconds());
        }
    }

    /** All my claims, in every institution, newest first. */
    @Transactional(readOnly = true)
    public List<MyClaimResponse> mine() {
        return claims.findByClaimantIdOrderByCreatedAtDesc(currentUser.claimantId()).stream()
                .map(this::toResponse)
                .toList();
    }

    /** "Actually, it's not mine" or "I found it at home". If it was approved, the item goes back in the box. */
    @Transactional
    public MyClaimResponse withdraw(UUID claimId) {
        Claim claim = myClaimInThisBox(claimId);
        Instant now = Instant.now(clock);
        boolean wasApproved;
        try {
            wasApproved = claim.withdraw(now);
        } catch (IllegalStateException e) {
            throw new ConflictException(e.getMessage());
        }
        if (wasApproved) {
            items.findById(claim.getItemId())
                    .ifPresent(item -> item.putBackInTheBox(LocalDate.now(clock), now, "Claim withdrawn"));
        }
        events.publishEvent(new ClaimChanged(TenantContext.get(), null, claim.getId(), AuditAction.CLAIM_WITHDRAWN,
                "A member of the public withdrew their claim for \"" + claim.getItemName() + "\""));
        return toResponse(claim);
    }

    /**
     * A fresh pickup code to show at the desk. Asking again makes a new one and the old one stops
     * working, so a screenshot shared by mistake can be cancelled.
     */
    @Transactional
    public PickupCodeResponse newPickupCode(UUID claimId) {
        Claim claim = myClaimInThisBox(claimId);
        String code = SecureTokens.newShortCode(8);
        try {
            claim.newPickupCode(pickupHash(code), Instant.now(clock));
        } catch (IllegalStateException e) {
            throw new ConflictException(e.getMessage());
        }
        return new PickupCodeResponse(code, claim.getPickupBy());
    }

    /** Used here and by staff at the desk: the same code always gives the same hash. */
    String pickupHash(String code) {
        return SecureTokens.keyedHash(securityProperties.jwtSecret(), "pickup:" + code.strip());
    }

    /** My claim, in the box from the address. Anyone else's claim (or another box's) is 404. */
    private Claim myClaimInThisBox(UUID claimId) {
        return claims.findByIdAndClaimantId(claimId, currentUser.claimantId())
                .filter(claim -> claim.getInstitutionId().equals(TenantContext.get()))
                .orElseThrow(() -> new NotFoundException("Claim not found"));
    }

    private MyClaimResponse toResponse(Claim claim) {
        Institution institution = institutions.findById(claim.getInstitutionId()).orElseThrow();
        return new MyClaimResponse(claim.getId(), institution.getName(), institution.getPublicCode(),
                claim.getItemName(), claim.getStatus(), claim.getDecisionReason(), claim.getPickupBy(),
                claim.getCreatedAt());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
