package com.foundhive.service;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.foundhive.dto.PageResponse;
import com.foundhive.dto.PublicBoxResponse;
import com.foundhive.dto.PublicItemResponse;
import com.foundhive.exception.NotFoundException;
import com.foundhive.model.Item;
import com.foundhive.model.ItemCategory;
import com.foundhive.model.ItemStatus;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.repository.ItemRepository;
import com.foundhive.tenant.TenantContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lesson 10: the lost property box as the public sees it, after scanning the QR code.
 * {@code PublicBoxInterceptor} has already picked the institution from the code.
 */
@Service
public class PublicBoxService {

    /** Only items still waiting for their owner. Returned, claimed and given-away items are hidden. */
    private static final Set<ItemStatus> IN_THE_BOX = Set.of(ItemStatus.HELD, ItemStatus.OVERDUE);

    private static final List<String> ALL_CATEGORIES =
            Arrays.stream(ItemCategory.values()).map(Enum::name).toList();

    private final InstitutionRepository institutions;
    private final ItemRepository items;
    private final PhotoLinks photoLinks;

    public PublicBoxService(InstitutionRepository institutions, ItemRepository items, PhotoLinks photoLinks) {
        this.institutions = institutions;
        this.items = items;
        this.photoLinks = photoLinks;
    }

    @Transactional(readOnly = true)
    public PublicBoxResponse box() {
        String name = institutions.findById(TenantContext.get()).orElseThrow().getName();
        long count = items.countByStatus(ItemStatus.HELD) + items.countByStatus(ItemStatus.OVERDUE);
        return new PublicBoxResponse(name, count);
    }

    /**
     * @param words    what the person typed, like "blue umbrella" (or nothing)
     * @param category only this category (or null for all)
     */
    @Transactional(readOnly = true)
    public PageResponse<PublicItemResponse> search(String words, ItemCategory category, int page, int size) {
        List<String> categories = category == null ? ALL_CATEGORIES : List.of(category.name());
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "dateFound", "createdAt"));
        Page<Item> result = items.searchPublic(IN_THE_BOX, categories, likePattern(words), pageable);
        return PageResponse.from(result, this::toPublic);
    }

    @Transactional(readOnly = true)
    public PublicItemResponse get(UUID id) {
        return items.findById(id)
                .filter(item -> IN_THE_BOX.contains(item.getStatus()))
                .map(this::toPublic)
                .orElseThrow(() -> new NotFoundException("Item not found"));
    }

    private PublicItemResponse toPublic(Item item) {
        return PublicItemResponse.from(item, item.isPhotoPublic() ? photoLinks.linkFor(item) : null);
    }

    /**
     * Turns "50% off_" into the LIKE pattern "%50\% off\_%".
     *
     * <p>In LIKE, {@code %} means "anything" and {@code _} means "any one character". If we didn't
     * put a backslash in front of them, someone typing "%" would match every item. It isn't
     * dangerous like SQL injection (the value is still a parameter), but the search would be wrong.
     */
    static String likePattern(String words) {
        if (words == null || words.isBlank()) {
            return "%";
        }
        String escaped = words.strip().toLowerCase()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
