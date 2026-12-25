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
 * "I found a black umbrella on the terrace and gave it to the barista."
 *
 * <p>A member of the public tells the place about something they found. Staff then add it to the box
 * as a normal item (and mark this LOGGED), or dismiss it.
 *
 * <p>Like lost reports, the table has a plain {@code institution_id}, filtered by hand: every
 * repository method names the institution.
 */
@Entity
@Table(name = "found_reports")
public class FoundReport {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Version
    private long version;

    @Column(nullable = false, updatable = false)
    private UUID institutionId;

    /** Null once the person deletes their account. */
    private UUID claimantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private ItemCategory category;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(nullable = false)
    private LocalDate dateFound;

    @Column(length = 200)
    private String whereFound;

    /** True if they already left it with staff; false if they still have it. */
    @Column(nullable = false)
    private boolean handedIn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FoundReportStatus status;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant closedAt;

    protected FoundReport() {
    }

    public FoundReport(UUID institutionId, UUID claimantId, ItemCategory category, String description,
            LocalDate dateFound, String whereFound, boolean handedIn) {
        this.institutionId = institutionId;
        this.claimantId = claimantId;
        this.category = category;
        this.description = description;
        this.dateFound = dateFound;
        this.whereFound = whereFound;
        this.handedIn = handedIn;
        this.status = FoundReportStatus.OPEN;
    }

    /** Staff are done with it: LOGGED or DISMISSED. Closing twice is refused. */
    public void close(FoundReportStatus outcome, Instant when) {
        if (outcome == FoundReportStatus.OPEN) {
            throw new IllegalArgumentException("Choose LOGGED or DISMISSED");
        }
        if (status != FoundReportStatus.OPEN) {
            throw new IllegalStateException("This report is already " + status.name().toLowerCase());
        }
        status = outcome;
        closedAt = when;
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

    public UUID getClaimantId() {
        return claimantId;
    }

    public ItemCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDateFound() {
        return dateFound;
    }

    public String getWhereFound() {
        return whereFound;
    }

    public boolean isHandedIn() {
        return handedIn;
    }

    public FoundReportStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }
}
