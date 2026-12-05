package com.foundhive.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.TenantId;
import org.hibernate.annotations.UuidGenerator;

/**
 * A place where people collect their items, like "Library front desk".
 *
 * <p>Each desk belongs to one institution. {@code @TenantId} means Hibernate fills in
 * {@code institution_id} on save and filters every query by it, just like {@link Item}.
 */
@Entity
@Table(name = "desks")
public class Desk {
    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @TenantId
    @Column(name = "institution_id", nullable = false, updatable = false)
    private UUID institutionId;

    @Version
    private long version;

    @Column(nullable = false, length = 80)
    private String name;

    /** When the desk is open, e.g. "Mon-Fri 9am-5pm". Optional. */
    @Column(length = 120)
    private String openingHours;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Desk() {
    }

    public Desk(String name, String openingHours) {
        this.name = name;
        this.openingHours = openingHours;
    }

    public long getVersion() {
        return version;
    }

    public UUID getId() {
        return id;
    }

    public UUID getInstitutionId() {
        return institutionId;
    }

    public String getName() {
        return name;
    }

    public String getOpeningHours() {
        return openingHours;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
