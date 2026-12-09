package com.foundhive.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.foundhive.event.ClaimChanged;
import com.foundhive.model.AuditAction;
import com.foundhive.model.Claim;
import com.foundhive.repository.ClaimRepository;
import com.foundhive.repository.ItemRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lesson 21: withdraws someone's open claims in ONE institution. Like {@code ClaimsBatch} (lesson 12),
 * it's a separate bean because the institution's badge must be pinned on (TenantContext) before the
 * transaction starts.
 */
@Component
public class ClaimantWithdrawals {

    private final ClaimRepository claims;
    private final ItemRepository items;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public ClaimantWithdrawals(ClaimRepository claims, ItemRepository items, ApplicationEventPublisher events,
            Clock clock) {
        this.claims = claims;
        this.items = items;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public void withdrawAll(UUID institutionId, List<UUID> claimIds) {
        Instant now = Instant.now(clock);
        for (Claim claim : claims.findAllById(claimIds)) {
            if (!claim.getStatus().isOpen()) {
                continue;
            }
            if (claim.withdraw(now)) {
                // It was approved and waiting to be collected: put it back in the box for others.
                items.findById(claim.getItemId())
                        .ifPresent(item -> item.putBackInTheBox(LocalDate.now(clock), now, "Claimant deleted their account"));
            }
            events.publishEvent(new ClaimChanged(institutionId, null, claim.getId(), AuditAction.CLAIM_WITHDRAWN,
                    "The claimant deleted their account, so their claim for \"" + claim.getItemName()
                            + "\" was withdrawn"));
        }
    }
}
