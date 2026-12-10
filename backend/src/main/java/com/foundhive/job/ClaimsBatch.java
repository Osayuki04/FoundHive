package com.foundhive.job;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.foundhive.event.ClaimChanged;
import com.foundhive.event.ClaimExpired;
import com.foundhive.model.AuditAction;
import com.foundhive.model.Claim;
import com.foundhive.model.ClaimStatus;
import com.foundhive.repository.ClaimRepository;
import com.foundhive.repository.ClaimantRepository;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.repository.ItemRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Lesson 12: the transactional half of {@link ClaimsJob} (see {@link OverdueBatch} for why it's separate). */
@Component
public class ClaimsBatch {

    private final ClaimRepository claims;
    private final ItemRepository items;
    private final ClaimantRepository claimants;
    private final InstitutionRepository institutions;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ClaimsBatch(ClaimRepository claims, ItemRepository items, ClaimantRepository claimants,
            InstitutionRepository institutions, ApplicationEventPublisher events, Clock clock) {
        this.claims = claims;
        this.items = items;
        this.claimants = claimants;
        this.institutions = institutions;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public void expire(UUID institutionId, List<UUID> claimIds) {
        Instant now = Instant.now(clock);
        LocalDate today = LocalDate.now(clock);
        String institutionName = institutions.findById(institutionId).orElseThrow().getName();
        for (Claim claim : claims.findAllById(claimIds)) {
            // Check again: they may have collected it since we looked.
            if (claim.getStatus() != ClaimStatus.APPROVED || now.isBefore(claim.getPickupBy())) {
                continue;
            }
            claim.expire(now);
            items.findById(claim.getItemId())
                    .ifPresent(item -> item.putBackInTheBox(today, now, "Not collected in time"));
            events.publishEvent(new ClaimChanged(institutionId, null, claim.getId(), AuditAction.CLAIM_EXPIRED,
                    "\"" + claim.getItemName() + "\" wasn't collected in time and went back in the box"));
            claimants.findById(claim.getClaimantId()).ifPresent(claimant -> events.publishEvent(
                    new ClaimExpired(claimant.getEmail(), institutionName, claim.getItemName())));
        }
    }

    @Transactional
    public int forgetOldAnswers(Instant endedBefore) {
        return claims.redactClosedBefore(endedBefore, Instant.now(clock));
    }
}
