package com.foundhive.job;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.foundhive.event.ItemStatusChanged;
import com.foundhive.event.ItemsBecameOverdue;
import com.foundhive.model.AppUser;
import com.foundhive.model.Item;
import com.foundhive.model.ItemStatus;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.repository.ItemRepository;
import com.foundhive.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lesson 8: marks one institution's items overdue, in one transaction.
 *
 * <p>It is a separate class from {@link OverdueItemsJob} on purpose: {@code @Transactional} only
 * works when the call comes from <b>another</b> bean (Spring wraps the bean in a "proxy" that starts
 * and ends the transaction; a call from inside the same class skips the wrapper).
 */
@Component
public class OverdueBatch {

    private final ItemRepository items;
    private final UserRepository users;
    private final InstitutionRepository institutions;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public OverdueBatch(ItemRepository items, UserRepository users, InstitutionRepository institutions,
            ApplicationEventPublisher events, Clock clock) {
        this.items = items;
        this.users = users;
        this.institutions = institutions;
        this.events = events;
        this.clock = clock;
    }

    /**
     * The caller has already pinned {@code institutionId} as the current tenant.
     *
     * @return how many items became overdue
     */
    @Transactional
    public int markOverdue(UUID institutionId, List<UUID> itemIds, LocalDate today) {
        Instant now = Instant.now(clock);
        List<String> lines = new ArrayList<>();
        for (Item item : items.findAllById(itemIds)) {
            // Check again: someone may have returned it since the SQL query ran.
            if (item.markOverdueIfDue(today, now)) {
                lines.add(item.getName() + " (found " + item.getDateFound() + ", due " + item.getDueDate() + ")");
                events.publishEvent(new ItemStatusChanged(institutionId, null, item.getId(), item.getName(),
                        ItemStatus.HELD, ItemStatus.OVERDUE));
            }
        }
        if (!lines.isEmpty()) {
            List<String> staffEmails = users.findByInstitutionIdOrderByDisplayNameAsc(institutionId).stream()
                    .filter(AppUser::isActive).map(AppUser::getEmail).toList();
            String institutionName = institutions.findById(institutionId).orElseThrow().getName();
            events.publishEvent(new ItemsBecameOverdue(institutionId, institutionName, staffEmails, lines));
        }
        return lines.size();
    }
}
