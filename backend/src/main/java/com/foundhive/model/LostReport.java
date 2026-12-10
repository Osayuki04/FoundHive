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
 * Lesson 11: "I lost a blue umbrella in the library on Tuesday."
 *
 * <p>Two jobs. If a matching item is handed in later, we email the person. And when they claim it
 * (lesson 12), a report written <b>before</b> the item was found is good evidence: a liar can't
 * describe an item before it exists in the box.
 *
 * <p>Like users, this table has a plain {@code institution_id}, filtered by hand (lesson 7): the
 * claimant's own list ("my reports") crosses institutions.
 */
@Entity
@Table(name = "lost_reports")
public class LostReport {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Version
    private long version;

    @Column(nullable = false, updatable = false)
    private UUID institutionId;

    @Column(nullable = false, updatable = false)
    private UUID claimantId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private ItemCategory category;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(nullable = false)
    private LocalDate dateLost;

    @Column(length = 200)
    private String whereLost;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LostReportStatus status;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant closedAt;

    protected LostReport() {
    }

    public LostReport(UUID institutionId, UUID claimantId, ItemCategory category, String description,
            LocalDate dateLost, String whereLost) {
        this.institutionId = institutionId;
        this.claimantId = claimantId;
        this.category = category;
        this.description = description;
        this.dateLost = dateLost;
        this.whereLost = whereLost;
        this.status = LostReportStatus.OPEN;
    }

    public void close(Instant when) {
        if (status == LostReportStatus.OPEN) {
            status = LostReportStatus.CLOSED;
            closedAt = when;
        }
    }

    public UUID getId() {
        return id;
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

    public LocalDate getDateLost() {
        return dateLost;
    }

    public String getWhereLost() {
        return whereLost;
    }

    public LostReportStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
