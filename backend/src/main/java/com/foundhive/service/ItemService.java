package com.foundhive.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

import com.foundhive.dto.CreateItemRequest;
import com.foundhive.dto.ItemResponse;
import com.foundhive.dto.PageResponse;
import com.foundhive.event.ItemAdded;
import com.foundhive.event.ItemClaimed;
import com.foundhive.exception.BadRequestException;
import com.foundhive.exception.ConflictException;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Accessory;
import com.foundhive.model.Bag;
import com.foundhive.model.Clothing;
import com.foundhive.model.Document;
import com.foundhive.model.Electronics;
import com.foundhive.model.Item;
import com.foundhive.model.ItemStatus;
import com.foundhive.model.Jewellery;
import com.foundhive.model.Keys;
import com.foundhive.model.Other;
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

    public ItemService(ItemRepository items, Clock clock, CurrentUser currentUser, ApplicationEventPublisher events) {
        this.items = items;
        this.clock = clock;
        this.currentUser = currentUser;
        this.events = events;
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
        Item saved = items.save(item);
        // Lesson 7: tell anyone who's listening. The audit log listener writes it down.
        events.publishEvent(new ItemAdded(TenantContext.get(), currentUser.id(), saved.getId(), saved.getName()));
        return ItemResponse.from(saved, today());
    }

    /**
     * Finds one item, or throws {@link NotFoundException} (which becomes 404).
     */
    @Transactional(readOnly = true)
    public ItemResponse get(UUID id) {
        return ItemResponse.from(findOrThrow(id), today());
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
        return PageResponse.from(result, item -> ItemResponse.from(item, today));
    }

    /**
     * Marks an item as claimed.
     *
     * @param expectedVersion the version the caller was looking at
     * @throws ConflictException if the item changed since the caller looked, or is already claimed
     */
    @Transactional
    public ItemResponse claim(UUID id, long expectedVersion) {
        Item item = findOrThrow(id);
        if (item.getVersion() != expectedVersion) {
            throw new ConflictException("This item was changed by someone else. Reload it and try again.");
        }
        if (item.getStatus() == ItemStatus.CLAIMED) {
            throw new ConflictException("This item has already been claimed.");
        }
        item.markClaimed();
        // No save() needed: inside a transaction, JPA notices the change and writes it at the end.
        // We flush now so the new version number is in the answer we send back.
        items.flush();
        events.publishEvent(new ItemClaimed(TenantContext.get(), currentUser.id(), item.getId(), item.getName()));
        return ItemResponse.from(item, today());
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
