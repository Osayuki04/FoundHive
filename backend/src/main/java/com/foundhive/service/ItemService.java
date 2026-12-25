package com.foundhive.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.foundhive.dto.ChangeItemStatusRequest;
import com.foundhive.dto.CreateItemRequest;
import com.foundhive.dto.ItemResponse;
import com.foundhive.dto.PageResponse;
import com.foundhive.dto.StaffLostReportResponse;
import com.foundhive.dto.UpdateItemRequest;
import com.foundhive.event.ItemAdded;
import com.foundhive.event.ItemPhotoChanged;
import com.foundhive.event.ItemStatusChanged;
import com.foundhive.event.ItemUpdated;
import com.foundhive.exception.BadRequestException;
import com.foundhive.exception.ConflictException;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Accessory;
import com.foundhive.model.Bag;
import com.foundhive.model.ClaimStatus;
import com.foundhive.model.Claimant;
import com.foundhive.model.Clothing;
import com.foundhive.model.Document;
import com.foundhive.model.Electronics;
import com.foundhive.model.Item;
import com.foundhive.model.ItemStatus;
import com.foundhive.model.Jewellery;
import com.foundhive.model.Keys;
import com.foundhive.model.Other;
import com.foundhive.repository.ClaimRepository;
import com.foundhive.repository.ClaimantRepository;
import com.foundhive.repository.DeskRepository;
import com.foundhive.repository.ItemRepository;
import com.foundhive.security.CurrentUser;
import com.foundhive.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The rules of the lost and found box. The controller asks, the service decides, the repository stores.
 *
 * <p>This class knows nothing about HTTP, JSON or web addresses. That means the same rules can be
 * used later from somewhere else (a scheduled job, a message queue...) and tested without a web server.
 */
@Service
public class ItemService {

    private final ItemRepository items;
    private final Clock clock;
    private final CurrentUser currentUser;
    private final ApplicationEventPublisher events;
    private final PhotoLinks photoLinks;
    private final ClaimRepository claims;
    private final DeskRepository desks;
    private final MatchingService matching;
    private final ClaimantRepository claimants;

    public ItemService(ItemRepository items, Clock clock, CurrentUser currentUser, ApplicationEventPublisher events,
            PhotoLinks photoLinks, ClaimRepository claims, DeskRepository desks, MatchingService matching,
            ClaimantRepository claimants) {
        this.items = items;
        this.clock = clock;
        this.currentUser = currentUser;
        this.events = events;
        this.photoLinks = photoLinks;
        this.claims = claims;
        this.desks = desks;
        this.matching = matching;
        this.claimants = claimants;
    }

    /**
     * Adds a found item to the box.
     */
    @Transactional
    public ItemResponse create(CreateItemRequest request) {
        Item item = newItemFrom(request);
        if (request.building() != null || request.room() != null) {
            item.setLocation(request.building(), request.room());
        }
        // Lesson 8: private details, who added it, and an optional different due date.
        item.setPrivateDetails(blankToNull(request.privateDetails()));
        item.setAddedBy(currentUser.id());
        item.setHidden(item.mustBeHidden() || Boolean.TRUE.equals(request.hidden()));
        if (request.deskId() != null) {
            item.setDeskId(checkedDesk(request.deskId()));
        }
        item.setStoredAt(blankToNull(request.storedAt()));
        if (request.dueDate() != null) {
            changeDueDate(item, request.dueDate());
        }
        Item saved = items.save(item);
        // Lesson 7: tell anyone who's listening. The audit log listener writes it down.
        events.publishEvent(new ItemAdded(TenantContext.get(), currentUser.id(), saved.getId(), saved.getName()));
        return toResponse(saved);
    }

    /**
     * Finds one item, or throws {@link NotFoundException} (which becomes 404).
     */
    @Transactional(readOnly = true)
    public ItemResponse get(UUID id) {
        return toResponse(findOrThrow(id));
    }

    /**
     * One page of items, most recently found first.
     *
     * @param status only items with this status, or {@code null} for all
     * @param page   which page, counting from 0
     * @param size   how many items per page
     */
    @Transactional(readOnly = true)
    public PageResponse<ItemResponse> list(ItemStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "dateFound", "createdAt"));
        Page<Item> result = status == null
                ? items.findAll(pageable)
                : items.findByStatus(status, pageable);
        LocalDate today = today();
        return PageResponse.from(result, item -> ItemResponse.from(item, today, photoLinks.linkFor(item)));
    }

    /**
     * Lesson 8: staff change an item's description, private details or due date.
     *
     * @throws ConflictException if the item changed since the caller looked at it
     */
    @Transactional
    public ItemResponse update(UUID id, UpdateItemRequest request) {
        Item item = findAtVersion(id, request.version());
        List<String> changed = new ArrayList<>();
        if (request.description() != null) {
            item.setDescription(blankToNull(request.description()));
            changed.add("description");
        }
        if (request.privateDetails() != null) {
            item.setPrivateDetails(blankToNull(request.privateDetails()));
            changed.add("private details");
        }
        if (request.dueDate() != null) {
            changeDueDate(item, request.dueDate());
            changed.add("due date");
        }
        if (request.photoPublic() != null) {
            try {
                item.setPhotoPublic(request.photoPublic());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException(e.getMessage());
            }
            changed.add("photo visibility");
        }
        if (request.deskId() != null) {
            item.setDeskId(checkedDesk(request.deskId()));
            changed.add("desk");
        }
        if (request.storedAt() != null) {
            item.setStoredAt(blankToNull(request.storedAt()));
            changed.add("storage spot");
        }
        if (request.hidden() != null) {
            try {
                item.setHidden(request.hidden());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException(e.getMessage());
            }
            changed.add(request.hidden() ? "hidden from the public list" : "listed publicly");
        }
        if (changed.isEmpty()) {
            throw new BadRequestException(
                    "Nothing to change: send description, privateDetails, dueDate, photoPublic, hidden, deskId or storedAt.");
        }
        items.flush();
        events.publishEvent(new ItemUpdated(TenantContext.get(), currentUser.id(), item.getId(), item.getName(),
                String.join(", ", changed)));
        return toResponse(item);
    }

    /**
     * Lesson 8: staff close an item. RETURNED from the box; DISPOSED or DONATED only once overdue.
     * The rules live in {@link Item#close}; here we turn a broken rule into a 409 answer.
     */
    @Transactional
    public ItemResponse changeStatus(UUID id, ChangeItemStatusRequest request) {
        Item item = findAtVersion(id, request.version());
        if (!request.status().isFinal()) {
            throw new BadRequestException("Staff can only set RETURNED, DISPOSED, DONATED or HANDED_TO_POLICE. "
                    + "The app sets the other statuses by itself.");
        }
        // Lesson 12: an item someone is claiming must go through the claim (approve, then pickup).
        if (claims.existsByInstitutionIdAndItemIdAndStatusIn(TenantContext.get(), id,
                Set.of(ClaimStatus.SUBMITTED, ClaimStatus.APPROVED))) {
            throw new ConflictException("This item has open claims. Decide them first, "
                    + "or hand it over with the pickup code.");
        }
        ItemStatus before = item.getStatus();
        try {
            item.close(request.status(), Instant.now(clock), blankToNull(request.note()));
        } catch (IllegalStateException e) {
            throw new ConflictException(e.getMessage());
        }
        items.flush();
        events.publishEvent(new ItemStatusChanged(TenantContext.get(), currentUser.id(), item.getId(),
                item.getName(), before, item.getStatus()));
        return toResponse(item);
    }

    /**
     * Lesson 9: the photo is already in storage under {@code newKey}; now point the item at it.
     * Called by {@link PhotoService}, which did the slow upload <b>before</b> this transaction began.
     */
    @Transactional
    public ItemResponse attachPhoto(UUID id, String newKey) {
        Item item = findOrThrow(id);
        String oldKey = item.replacePhoto(newKey);
        items.flush();
        events.publishEvent(new ItemPhotoChanged(TenantContext.get(), currentUser.id(), item.getId(),
                item.getName(), "added a photo to", oldKey));
        return toResponse(item);
    }

    /** Lesson 9: takes the photo off the item. The file is deleted once this is saved. */
    @Transactional
    public ItemResponse removePhoto(UUID id) {
        Item item = findOrThrow(id);
        String oldKey = item.removePhoto();
        if (oldKey == null) {
            throw new NotFoundException("This item has no photo");
        }
        items.flush();
        events.publishEvent(new ItemPhotoChanged(TenantContext.get(), currentUser.id(), item.getId(),
                item.getName(), "removed the photo of", oldKey));
        return toResponse(item);
    }

    /** Fails with 404 if the item isn't in the caller's institution. */
    @Transactional(readOnly = true)
    public void checkExists(UUID id) {
        findOrThrow(id);
    }

    /**
     * Staff: open lost reports that look like this item, best first, with each person's email so
     * staff can get in touch.
     */
    @Transactional(readOnly = true)
    public List<StaffLostReportResponse> possibleOwners(UUID id) {
        Item item = findOrThrow(id);
        return matching.reportsLike(item).stream()
                .map(report -> StaffLostReportResponse.from(report,
                        claimants.findById(report.getClaimantId()).map(Claimant::getEmail).orElse(null)))
                .toList();
    }

    /** The desk must be one of this institution's (the repository only sees this institution's desks). */
    private UUID checkedDesk(UUID deskId) {
        if (!desks.existsById(deskId)) {
            throw new BadRequestException("That desk doesn't exist here.");
        }
        return deskId;
    }

    private ItemResponse toResponse(Item item) {
        return ItemResponse.from(item, today(), photoLinks.linkFor(item));
    }

    private void changeDueDate(Item item, LocalDate newDueDate) {
        try {
            item.changeDueDate(newDueDate, today(), Instant.now(clock));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        } catch (IllegalStateException e) {
            throw new ConflictException(e.getMessage());
        }
    }

    /** Finds the item and checks nobody changed it since the caller looked (lesson 3's version check). */
    private Item findAtVersion(UUID id, long expectedVersion) {
        Item item = findOrThrow(id);
        if (item.getVersion() != expectedVersion) {
            throw new ConflictException("This item was changed by someone else. Reload it and try again.");
        }
        return item;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private Item findOrThrow(UUID id) {
        return items.findById(id).orElseThrow(() -> new NotFoundException("Item not found"));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    /**
     * Builds the right subclass for the category, like the factory in your 5CS019 app.
     */
    private Item newItemFrom(CreateItemRequest r) {
        return switch (r.category()) {
            case ELECTRONICS -> new Electronics(r.name(), r.description(), r.dateFound(), r.brand(), r.serialNumber());
            case CLOTHING -> new Clothing(r.name(), r.description(), r.dateFound(), r.size(), r.colour());
            case DOCUMENT -> new Document(r.name(), r.description(), r.dateFound(), r.documentType(), r.ownerName());
            case BAG -> new Bag(r.name(), r.description(), r.dateFound(), r.brand(), r.colour(), r.contentsDescription());
            case ACCESSORY -> new Accessory(r.name(), r.description(), r.dateFound(), r.accessoryType(), r.colour());
            case JEWELLERY -> new Jewellery(r.name(), r.description(), r.dateFound(), r.material(),
                    r.estimatedValue() == null ? 0 : r.estimatedValue());
            case KEYS -> new Keys(r.name(), r.description(), r.dateFound(),
                    required(r.numberOfKeys(), "Keys must say how many keys there are (numberOfKeys)"),
                    Boolean.TRUE.equals(r.hasKeyring()));
            case OTHER -> new Other(r.name(), r.description(), r.dateFound(), r.kind());
        };
    }

    private static <T> T required(T value, String message) {
        if (value == null) {
            throw new BadRequestException(message);
        }
        return value;
    }
}
