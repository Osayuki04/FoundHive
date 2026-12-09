package com.foundhive.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.foundhive.config.PublicBoxProperties;
import com.foundhive.event.PossibleMatchFound;
import com.foundhive.model.Institution;
import com.foundhive.model.Item;
import com.foundhive.model.ItemCategory;
import com.foundhive.model.ItemStatus;
import com.foundhive.model.LostReport;
import com.foundhive.model.LostReportStatus;
import com.foundhive.repository.ClaimantRepository;
import com.foundhive.repository.InstitutionRepository;
import com.foundhive.repository.ItemRepository;
import com.foundhive.repository.LostReportRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lesson 11: "does this found item look like that lost report?"
 *
 * <p>Deliberately simple: same category, found within a sensible time after it was lost, and at
 * least one shared word ("umbrella", "blue"). It will sometimes suggest the wrong item; that's fine,
 * because a person looks and a member of staff decides (lesson 12). Missing a real match would be worse.
 */
@Service
public class MatchingService {

    /** An item can be found up to 60 days after it was lost, or the day before (people get dates wrong). */
    static final int DAYS_AFTER = 60;
    static final int DAYS_BEFORE = 1;

    private static final Set<ItemStatus> IN_THE_BOX = Set.of(ItemStatus.HELD, ItemStatus.OVERDUE);

    private final ItemRepository items;
    private final LostReportRepository reports;
    private final ClaimantRepository claimants;
    private final InstitutionRepository institutions;
    private final PublicBoxProperties publicBox;
    private final ApplicationEventPublisher events;

    public MatchingService(ItemRepository items, LostReportRepository reports, ClaimantRepository claimants,
            InstitutionRepository institutions, PublicBoxProperties publicBox,
            ApplicationEventPublisher events) {
        this.items = items;
        this.reports = reports;
        this.claimants = claimants;
        this.institutions = institutions;
        this.publicBox = publicBox;
        this.events = events;
    }

    /** A report was just filed: which items already in the box look like it? (Current institution.) */
    public List<Item> itemsLike(LostReport report) {
        Set<String> reportWords = Words.significant(report.getDescription());
        return items.findByStatusInAndCategoryCodeAndDateFoundBetween(IN_THE_BOX, report.getCategory().name(),
                        report.getDateLost().minusDays(DAYS_BEFORE), report.getDateLost().plusDays(DAYS_AFTER))
                .stream()
                .filter(item -> Words.overlap(reportWords, Words.significant(item.getName(), item.getDescription())))
                .limit(5)
                .toList();
    }

    /**
     * An item was just added: email everyone whose open report looks like it.
     *
     * <p>{@code REQUIRES_NEW}: this runs after the item's own transaction has finished (see
     * {@code MatchingListener}), so it needs a fresh transaction of its own.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void checkNewItem(UUID institutionId, UUID itemId) {
        Item item = items.findById(itemId).orElse(null);
        if (item == null || !IN_THE_BOX.contains(item.getStatus())) {
            return;
        }
        LocalDate found = item.getDateFound();
        Set<String> itemWords = Words.significant(item.getName(), item.getDescription());
        List<LostReport> candidates = reports.findByInstitutionIdAndStatusAndCategoryAndDateLostBetween(
                institutionId, LostReportStatus.OPEN, ItemCategory.valueOf(item.getCategoryCode()),
                found.minusDays(DAYS_AFTER), found.plusDays(DAYS_BEFORE));
        Institution institution = null;
        for (LostReport report : candidates) {
            if (!Words.overlap(itemWords, Words.significant(report.getDescription()))) {
                continue;
            }
            if (reports.rememberMatch(report.getId(), item.getId()) == 0) {
                continue;   // we already told them about this item
            }
            if (institution == null) {
                institution = institutions.findById(institutionId).orElseThrow();
            }
            String email = claimants.findById(report.getClaimantId()).orElseThrow().getEmail();
            events.publishEvent(new PossibleMatchFound(email, institution.getName(), item.getName(), found,
                    publicBox.linkFor(institution.getPublicCode())));
        }
    }
}
