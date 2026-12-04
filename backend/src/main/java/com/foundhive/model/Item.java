package com.foundhive.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.TenantId;
import org.hibernate.annotations.UuidGenerator;

/**
 * A found item waiting in the lost and found box. Your 5CS019 {@code Item}, now stored by JPA.
 *
 * <p>Every subclass lives in the same {@code items} table. The {@code category} column
 * tells Hibernate which subclass to build when it reads a row back.
 */
@Entity
@Table(name = "items")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "category", length = 20)
public abstract class Item {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Version
    private long version;

    /**
     * Which institution's box this item is in. {@code @TenantId} tells Hibernate to fill it in
     * by itself on save, and to only ever load items of the current institution (lesson 4).
     */
    @TenantId
    @Column(name = "institution_id", nullable = false, updatable = false)
    private UUID institutionId;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private LocalDate dateFound;

    @Embedded
    private Location location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ItemStatus status;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Only for JPA, which needs to create an empty object before filling in its fields.
     */
    protected Item() {
    }

    protected Item(String name, String description, LocalDate dateFound) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Item name cannot be empty");
        }
        if (dateFound == null) {
            throw new IllegalArgumentException("Date found is required");
        }
        this.name = name;
        this.description = description;
        this.dateFound = dateFound;
        this.status = ItemStatus.HELD;
    }

    /**
     * @return the category name shown to people, e.g. "Electronics"
     */
    public abstract String getCategory();

    /**
     * @return how many days this kind of item is kept before it becomes overdue
     */
    public abstract int getHoldingDays();

    /**
     * @return the last day the item is held before it becomes overdue
     */
    public LocalDate getDueDate() {
        return dateFound.plusDays(getHoldingDays());
    }

    /**
     * @param today the date to check against (passed in, so tests can choose it)
     * @return true if the item is still held and today is after its due date
     */
    public boolean isOverdue(LocalDate today) {
        return status == ItemStatus.HELD && today.isAfter(getDueDate());
    }

    /**
     * @param today the date to count to
     * @return how many days the item has been in the box
     */
    public long getDaysWaiting(LocalDate today) {
        return ChronoUnit.DAYS.between(dateFound, today);
    }

    /**
     * Records where the item was found. A location can only be set once.
     *
     * @param building the building
     * @param room     the room or area
     */
    public void setLocation(String building, String room) {
        if (location != null) {
            throw new IllegalStateException("Location for item " + id + " has already been set");
        }
        this.location = new Location(building, room);
    }

    /**
     * Marks the item as claimed. An item can only be claimed once.
     */
    public void markClaimed() {
        if (status == ItemStatus.CLAIMED) {
            throw new IllegalStateException("Item " + id + " has already been claimed");
        }
        this.status = ItemStatus.CLAIMED;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public UUID getId() {
        return id;
    }

    public UUID getInstitutionId() {
        return institutionId;
    }

    public long getVersion() {
        return version;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDateFound() {
        return dateFound;
    }

    public Location getLocation() {
        return location;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return getCategory() + " " + id + " " + name + " (" + status + ")";
    }
}
