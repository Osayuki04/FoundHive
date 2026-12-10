package com.foundhive.listener;

import com.foundhive.event.ItemPhotoChanged;
import com.foundhive.storage.PhotoStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Lesson 9: deletes a photo file once nothing points at it any more.
 *
 * <p>AFTER_COMMIT, like the emails: if the database change were rolled back, the item would still
 * point at the old photo, so we must not have deleted it.
 */
@Component
public class StorageCleanupListener {

    private static final Logger log = LoggerFactory.getLogger(StorageCleanupListener.class);

    private final PhotoStorage storage;

    public StorageCleanupListener(PhotoStorage storage) {
        this.storage = storage;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPhotoChanged(ItemPhotoChanged event) {
        if (event.oldPhotoKey() == null) {
            return;
        }
        try {
            storage.delete(event.oldPhotoKey());
        } catch (RuntimeException e) {
            // Not worth failing for: the worst case is a forgotten file. Lesson 19 adds a clean-up rule.
            log.warn("Could not delete old photo {}", event.oldPhotoKey(), e);
        }
    }
}
