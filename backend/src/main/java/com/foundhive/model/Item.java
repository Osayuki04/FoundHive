package com.foundhive.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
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

    /**
     * Lesson 8: details only staff can see, like "blue Casio calculator inside, name sticker 'J.O.'".
     * They are never sent to the public. Staff compare them with what a claimant says (lesson 12).
     */
    @Column(length = 1000)
    private String privateDetails;

    @Column(nullable = false)
    private LocalDate dateFound;

    /**
     * Lesson 8: the last day the item is kept. It starts as date found + the category's holding
     * days, and staff can change it.
     */
    @Column(nullable = false)
    private LocalDate dueDate;

    @Embedded
    private Location location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ItemStatus status;

    private Instant statusChangedAt;

    @Column(length = 500)
    private String statusNote;

    /** Lesson 8: the member of staff who added the item. */
    @Column(updatable = false)
    private UUID addedBy;

    /**
     * Lesson 10: the category column again, as plain text, so searches can filter on it. Read-only:
     * Hibernate fills the column itself from the subclass (see {@code @DiscriminatorValue}).
     */
    @Column(name = "category", insertable = false, updatable = false)
    private String categoryCode;

    /** Lesson 9: the photo's name in file storage, or null if there's no photo. */
    @Column(length = 300)
    private String photoKey;

    /** Lesson 9: can the public see the photo (lesson 10)? */
    @Column(nullable = false)
    private boolean photoPublic;

    /** In the box, but not on the public list: the owner describes it in a lost report instead. */
    @Column(nullable = false)
    private boolean hidden;

    /** The desk people collect it from, or null. */
    private UUID deskId;

    /** Exactly where it is, like "Drawer 2" or "Shelf B". Staff only. */
    @Column(length = 100)
    private String storedAt;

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
        this.dueDate = dateFound.plusDays(getHoldingDays());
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
        return dueDate;
    }

    /**
     * True if the item is overdue: either the nightly job already marked it, or it is still HELD
     * and today is after its due date (the job just hasn't run yet).
     *
     * @param today the date to check against (passed in, so tests can choose it)
     */
    public boolean isOverdue(LocalDate today) {
        return status == ItemStatus.OVERDUE || (status == ItemStatus.HELD && today.isAfter(dueDate));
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

    // ---- Lesson 8: the item's life. Each method checks the move is allowed, like a board game rule. ----

    /**
     * The nightly job calls this. Only a HELD item whose due date has passed becomes OVERDUE.
     *
     * @return true if the status changed
     */
    public boolean markOverdueIfDue(LocalDate today, Instant now) {
        if (status != ItemStatus.HELD || !today.isAfter(dueDate)) {
            return false;
        }
        moveTo(ItemStatus.OVERDUE, now, "Kept past its due date");
        return true;
    }

    /**
     * A claim was approved (lesson 12). The item waits at the desk for its owner.
     */
    public void markClaimed() {
        if (status != ItemStatus.HELD && status != ItemStatus.OVERDUE) {
            throw new IllegalStateException("Item " + id + " can't be claimed while it is " + status);
        }
        this.status = ItemStatus.CLAIMED;
    }

    /**
     * The approved owner never came (lesson 12): the item goes back in the box.
     */
    /** Lesson 12: a claim was approved. The item waits at the desk for its owner. */
    public void markClaimed(Instant now, String note) {
        markClaimed();
        moveTo(ItemStatus.CLAIMED, now, note);
    }

    public void putBackInTheBox(LocalDate today, Instant now, String note) {
        if (status != ItemStatus.CLAIMED) {
            throw new IllegalStateException("Only a claimed item can go back in the box");
        }
        moveTo(today.isAfter(dueDate) ? ItemStatus.OVERDUE : ItemStatus.HELD, now, note);
    }

    /**
     * The item leaves the box for good. Which moves are allowed:
     * <ul>
     *   <li>RETURNED: from HELD, OVERDUE or CLAIMED (it went back to its owner)</li>
     *   <li>DISPOSED or DONATED: only from OVERDUE (we kept it as long as we promised)</li>
     *   <li>HANDED_TO_POLICE: from HELD or OVERDUE, at any time</li>
     * </ul>
     */
    public void close(ItemStatus finalStatus, Instant now, String note) {
        if (!finalStatus.isFinal()) {
            throw new IllegalArgumentException(finalStatus + " is not an end status");
        }
        if (status.isFinal()) {
            throw new IllegalStateException("This item is already " + status.name().toLowerCase() + ".");
        }
        if (finalStatus == ItemStatus.HANDED_TO_POLICE) {
            if (status != ItemStatus.HELD && status != ItemStatus.OVERDUE) {
                throw new IllegalStateException("Only items waiting in the box can go to the police.");
            }
        } else if (finalStatus != ItemStatus.RETURNED && status != ItemStatus.OVERDUE) {
            throw new IllegalStateException("Only overdue items can be " + finalStatus.name().toLowerCase()
                    + ". This one is due on " + dueDate + ".");
        }
        moveTo(finalStatus, now, note);
    }

    /**
     * Staff decided to keep the item for a different length of time. Moving the date into the
     * future puts an OVERDUE item back to HELD.
     */
    public void changeDueDate(LocalDate newDueDate, LocalDate today, Instant now) {
        if (status != ItemStatus.HELD && status != ItemStatus.OVERDUE) {
            throw new IllegalStateException("The due date can only change while the item is in the box");
        }
        if (newDueDate.isBefore(dateFound)) {
            throw new IllegalArgumentException("The due date can't be before the day it was found");
        }
        this.dueDate = newDueDate;
        if (status == ItemStatus.OVERDUE && !today.isAfter(newDueDate)) {
            moveTo(ItemStatus.HELD, now, "Due date moved to " + newDueDate);
        }
    }

    private void moveTo(ItemStatus newStatus, Instant now, String note) {
        this.status = newStatus;
        this.statusChangedAt = now;
        this.statusNote = note;
    }

    /**
     * Lesson 9: can a photo of this kind of item ever be shown to the public? A photo of a phone or a
     * ring shows exactly what a liar would need to describe to claim it, and a photo of a passport
     * shows someone's personal data. Those subclasses answer false.
     */
    public boolean photoCanBePublic() {
        return true;
    }

    /**
     * Some things are never listed publicly at all, not even by name: a passport's name and type are
     * personal data. Those subclasses answer true, and {@link #setHidden} won't un-hide them.
     */
    public boolean mustBeHidden() {
        return false;
    }

    /** Takes the item off the public list, or puts it back. */
    public void setHidden(boolean hidden) {
        if (!hidden && mustBeHidden()) {
            throw new IllegalArgumentException(getCategory() + " items are never listed publicly.");
        }
        this.hidden = hidden;
    }

    public boolean isHidden() {
        return hidden;
    }

    public UUID getDeskId() {
        return deskId;
    }

    public void setDeskId(UUID deskId) {
        this.deskId = deskId;
    }

    public String getStoredAt() {
        return storedAt;
    }

    public void setStoredAt(String storedAt) {
        this.storedAt = storedAt;
    }

    /**
     * Words a lost report can match on: name, description, where it was found, and the extras the
     * subclasses know about (colour, brand...). Never the private details: they're for checking claims.
     */
    public List<String> matchTexts() {
        List<String> texts = new ArrayList<>(List.of(name == null ? "" : name, description == null ? "" : description));
        if (location != null) {
            texts.add(location.building() == null ? "" : location.building());
            texts.add(location.room() == null ? "" : location.room());
        }
        texts.addAll(extraMatchTexts());
        return texts;
    }

    /** Subclasses add their own words, like a bag's colour and brand. */
    protected List<String> extraMatchTexts() {
        return List.of();
    }

    /**
     * Lesson 9: puts a new photo on the item.
     *
     * @return the key of the photo it replaced (to delete from storage), or null
     */
    public String replacePhoto(String newKey) {
        String old = this.photoKey;
        this.photoKey = newKey;
        return old;
    }

    /** @return the key of the removed photo, or null if there wasn't one */
    public String removePhoto() {
        String old = this.photoKey;
        this.photoKey = null;
        this.photoPublic = false;
        return old;
    }

    public void setPhotoPublic(boolean photoPublic) {
        if (photoPublic && !photoCanBePublic()) {
            throw new IllegalArgumentException("Photos of " + getCategory().toLowerCase()
                    + " items stay private, so only the real owner can describe them.");
        }
        this.photoPublic = photoPublic;
    }

    /** Lesson 10: the category as stored, like "BAG". */
    public String getCategoryCode() {
        return categoryCode;
    }

    public String getPhotoKey() {
        return photoKey;
    }

    public boolean isPhotoPublic() {
        return photoPublic;
    }

    public void setPrivateDetails(String privateDetails) {
        this.privateDetails = privateDetails;
    }

    /** Only called once, when the item is first added. */
    public void setAddedBy(UUID userId) {
        if (this.addedBy != null) {
            throw new IllegalStateException("addedBy is already set");
        }
        this.addedBy = userId;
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

    public String getPrivateDetails() {
        return privateDetails;
    }

    public Instant getStatusChangedAt() {
        return statusChangedAt;
    }

    public String getStatusNote() {
        return statusNote;
    }

    public UUID getAddedBy() {
        return addedBy;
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
