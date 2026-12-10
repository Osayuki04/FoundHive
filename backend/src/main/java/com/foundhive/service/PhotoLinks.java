package com.foundhive.service;

import com.foundhive.config.StorageProperties;
import com.foundhive.model.Item;
import com.foundhive.storage.PhotoStorage;
import org.springframework.stereotype.Component;

/**
 * Lesson 9: makes the short-lived link the app uses to show an item's photo.
 *
 * <p>Photos are never public files. Each answer about an item carries a fresh link that stops
 * working after a few minutes, like a cinema ticket for one showing.
 */
@Component
public class PhotoLinks {

    private final PhotoStorage storage;
    private final StorageProperties properties;

    public PhotoLinks(PhotoStorage storage, StorageProperties properties) {
        this.storage = storage;
        this.properties = properties;
    }

    /** @return a temporary link to the item's photo, or null if it has none */
    public String linkFor(Item item) {
        return item.getPhotoKey() == null ? null : storage.temporaryLink(item.getPhotoKey(), properties.linkLifetime());
    }
}
