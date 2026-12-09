package com.foundhive.listener;

import com.foundhive.event.ItemAdded;
import com.foundhive.service.MatchingService;
import com.foundhive.tenant.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Lesson 11: when staff add an item, look for lost reports it might answer.
 *
 * <p>AFTER_COMMIT, like the emails: only once the item is really saved. And if matching fails, the
 * item is still added; adding an item must never fail because of a lost report.
 */
@Component
public class MatchingListener {

    private static final Logger log = LoggerFactory.getLogger(MatchingListener.class);

    private final MatchingService matchingService;

    public MatchingListener(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onItemAdded(ItemAdded event) {
        TenantContext.set(event.institutionId());   // already set in a web request; set it anyway, to be sure
        try {
            matchingService.checkNewItem(event.institutionId(), event.itemId());
        } catch (RuntimeException e) {
            log.warn("Matching failed for item {}", event.itemId(), e);
        }
    }
}
