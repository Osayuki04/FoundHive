package com.foundhive.model;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

/**
 * Lesson 12: someone says an item is theirs, and explains why.
 *
 * <p>The rules for moving between statuses live here, in the entity, like {@link Item#close}: the
 * service can't forget one. Every method throws {@link IllegalStateException} for a move that isn't
 * allowed; the service turns that into 409.
 *
 * <p>Filtered by hand, like lost reports: a claimant's "my claims" list crosses institutions.
 */
@Entity
@Table(name = "claims")
public class Claim {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Version
    private long version;

    @Column(nullable = false, updatable = false)
    private UUID institutionId;

    @Column(nullable = false, updatable = false)
    private UUID itemId;

    @Column(nullable = false, updatable = false)
    private UUID claimantId;

    /** A copy of the item's name when the claim was made. */
    @Column(nullable = false, updatable = false, length = 120)
    private String itemName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ClaimStatus status;

    @Column(length = 120)
    private String fullName;

    @Column(length = 40)
    private String phone;

    @Column(length = 2000)
    private String description;

    private LocalDate dateLost;

    @Column(length = 200)
    private String whereLost;

    private UUID decidedBy;
    private Instant decidedAt;

    @Column(length = 500)
    private String decisionReason;

    @Column(length = 64)
    private String pickupCodeHash;

    private Instant pickupBy;
    private UUID collectedBy;
    private Instant collectedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant closedAt;
    private Instant redactedAt;

    protected Claim() {
    }

    public Claim(UUID institutionId, UUID itemId, String itemName, UUID claimantId, String fullName, String phone,
            String description, LocalDate dateLost, String whereLost) {
        this.institutionId = institutionId;
        this.itemId = itemId;
        this.itemName = itemName;
        this.claimantId = claimantId;
        this.fullName = fullName;
        this.phone = phone;
        this.description = description;
        this.dateLost = dateLost;
        this.whereLost = whereLost;
        this.status = ClaimStatus.SUBMITTED;
    }

    public void approve(UUID staffId, Instant now, Instant pickupBy) {
        requireStatus(ClaimStatus.SUBMITTED, "approved");
        this.status = ClaimStatus.APPROVED;
        this.decidedBy = staffId;
        this.decidedAt = now;
        this.pickupBy = pickupBy;
    }

    public void reject(UUID staffId, Instant now, String reason) {
        requireStatus(ClaimStatus.SUBMITTED, "rejected");
        this.status = ClaimStatus.REJECTED;
        this.decidedBy = staffId;
        this.decidedAt = now;
        this.decisionReason = reason;
        this.closedAt = now;
    }

    /** @return true if it had been approved (so the item must go back in the box) */
    public boolean withdraw(Instant now) {
        if (!status.isOpen()) {
            throw new IllegalStateException("This claim is already " + status.name().toLowerCase() + ".");
        }
        boolean wasApproved = status == ClaimStatus.APPROVED;
        this.status = ClaimStatus.WITHDRAWN;
        this.pickupCodeHash = null;
        this.closedAt = now;
        return wasApproved;
    }

    /** A new pickup code replaces the old one: only the newest code works. */
    public void newPickupCode(String codeHash, Instant now) {
        requireStatus(ClaimStatus.APPROVED, "collected");
        if (!now.isBefore(pickupBy)) {
            throw new IllegalStateException("The time to collect this item has run out.");
        }
        this.pickupCodeHash = codeHash;
    }

    public void collected(UUID staffId, Instant now) {
        requireStatus(ClaimStatus.APPROVED, "collected");
        if (!now.isBefore(pickupBy)) {
            throw new IllegalStateException("The time to collect this item has run out.");
        }
        this.status = ClaimStatus.COLLECTED;
        this.collectedBy = staffId;
        this.collectedAt = now;
        this.pickupCodeHash = null;
        this.closedAt = now;
    }

    public void expire(Instant now) {
        requireStatus(ClaimStatus.APPROVED, "expired");
        this.status = ClaimStatus.EXPIRED;
        this.pickupCodeHash = null;
        this.closedAt = now;
    }

    /** Lesson 12: 90 days after the end, forget the personal parts. The outcome stays. */
    public void redact(Instant now) {
        this.fullName = null;
        this.phone = null;
        this.description = null;
        this.whereLost = null;
        this.dateLost = null;
        this.redactedAt = now;
    }

    private void requireStatus(ClaimStatus needed, String verb) {
        if (status != needed) {
            throw new IllegalStateException("This claim is " + status.name().toLowerCase()
                    + ", so it can't be " + verb + ".");
        }
    }

    public UUID getId() {
        return id;
    }

    public long getVersion() {
        return version;
    }

    public UUID getInstitutionId() {
        return institutionId;
    }

    public UUID getItemId() {
        return itemId;
    }

    public UUID getClaimantId() {
        return claimantId;
    }

    public String getItemName() {
        return itemName;
    }

    public ClaimStatus getStatus() {
        return status;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhone() {
        return phone;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDateLost() {
        return dateLost;
    }

    public String getWhereLost() {
        return whereLost;
    }

    public UUID getDecidedBy() {
        return decidedBy;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public String getDecisionReason() {
        return decisionReason;
    }

    public Instant getPickupBy() {
        return pickupBy;
    }

    public UUID getCollectedBy() {
        return collectedBy;
    }

    public Instant getCollectedAt() {
        return collectedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getRedactedAt() {
        return redactedAt;
    }
}
