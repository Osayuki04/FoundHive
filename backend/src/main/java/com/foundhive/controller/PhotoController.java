package com.foundhive.controller;

import java.time.Duration;

import com.foundhive.config.StorageProperties;
import com.foundhive.storage.DatabasePhotoStorage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Hands out a photo kept in the database, to anyone holding a link {@link DatabasePhotoStorage} made.
 * No login: like an S3 link, the signature in the link is the permission, and it runs out.
 */
@RestController
@RequestMapping(DatabasePhotoStorage.PATH)
@ConditionalOnProperty(prefix = "foundhive.storage", name = "kind", havingValue = "database")
public class PhotoController {

    private final DatabasePhotoStorage storage;
    private final Duration lifetime;

    public PhotoController(DatabasePhotoStorage storage, StorageProperties properties) {
        this.storage = storage;
        this.lifetime = properties.linkLifetime();
    }

    @GetMapping
    public ResponseEntity<byte[]> photo(@RequestParam String key, @RequestParam long expires, @RequestParam String sig) {
        if (!storage.isValid(key, expires, sig)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        byte[] jpeg = storage.load(key);
        if (jpeg == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                // The phone may keep it while the link is good, but no shared cache should.
                .cacheControl(CacheControl.maxAge(lifetime).cachePrivate())
                .body(jpeg);
    }
}
