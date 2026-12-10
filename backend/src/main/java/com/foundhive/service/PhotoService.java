package com.foundhive.service;

import java.io.IOException;
import java.util.UUID;

import com.foundhive.dto.ItemResponse;
import com.foundhive.exception.BadRequestException;
import com.foundhive.storage.PhotoStorage;
import com.foundhive.tenant.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Lesson 9: adding a photo to an item.
 *
 * <p>The order matters:
 * <ol>
 *   <li>check the item exists (404 otherwise),</li>
 *   <li>clean the photo (400 if it isn't one),</li>
 *   <li>upload it to storage (slow: a network trip),</li>
 *   <li>only then open a short database transaction to point the item at it.</li>
 * </ol>
 * Holding a database transaction open during a slow upload would keep a database connection busy
 * doing nothing. There are only a few connections (10 by default), so ten slow uploads at once would
 * freeze the whole app.
 *
 * <p>This class has no {@code @Transactional} on purpose.
 */
@Service
public class PhotoService {

    private final ItemService itemService;
    private final PhotoCleaner cleaner;
    private final PhotoStorage storage;

    public PhotoService(ItemService itemService, PhotoCleaner cleaner, PhotoStorage storage) {
        this.itemService = itemService;
        this.cleaner = cleaner;
        this.storage = storage;
    }

    public ItemResponse upload(UUID itemId, MultipartFile file) {
        itemService.checkExists(itemId);
        byte[] clean = cleaner.clean(read(file));
        // A new random name every time, so an old link can never show the new photo.
        String key = "institutions/" + TenantContext.get() + "/items/" + itemId + "/" + UUID.randomUUID() + ".jpg";
        storage.save(key, clean);
        try {
            return itemService.attachPhoto(itemId, key);
        } catch (RuntimeException e) {
            // The database said no (for example the item was just deleted): don't leave the file behind.
            storage.delete(key);
            throw e;
        }
    }

    private static byte[] read(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Choose a photo to upload.");
        }
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("The upload didn't finish. Try again.");
        }
    }
}
