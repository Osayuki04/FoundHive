package com.foundhive.storage;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import com.foundhive.config.SecurityProperties;
import com.foundhive.security.SecureTokens;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Keeps photos in the database (the photo_files table) and has the API serve them, so a phone that can
 * reach the API can always see them. On when {@code foundhive.storage.kind} is "database".
 *
 * <p>Links work like the S3 ones: each carries an expiry time and a signature made with our secret, so
 * a link can't be guessed, changed or used after it runs out. {@code PhotoController} checks both.
 *
 * <p>Photos saved before the switch are still in S3 storage. The first time one is asked for, it is
 * copied in from there, so nothing has to be moved by hand.
 */
@Component
@Primary
@ConditionalOnProperty(prefix = "foundhive.storage", name = "kind", havingValue = "database")
public class DatabasePhotoStorage implements PhotoStorage {

    public static final String PATH = "/api/v1/photos";

    private static final Logger log = LoggerFactory.getLogger(DatabasePhotoStorage.class);

    private final JdbcTemplate jdbc;
    private final S3PhotoStorage older;
    private final String secret;

    public DatabasePhotoStorage(JdbcTemplate jdbc, S3PhotoStorage older, SecurityProperties security) {
        this.jdbc = jdbc;
        this.older = older;
        this.secret = security.jwtSecret();
    }

    @Override
    public void save(String key, byte[] jpeg) {
        jdbc.update("""
                INSERT INTO photo_files (photo_key, jpeg) VALUES (?, ?)
                ON CONFLICT (photo_key) DO UPDATE SET jpeg = EXCLUDED.jpeg, created_at = now()
                """, key, jpeg);
    }

    @Override
    public byte[] load(String key) {
        List<byte[]> rows = jdbc.query("SELECT jpeg FROM photo_files WHERE photo_key = ?",
                (row, n) -> row.getBytes(1), key);
        if (!rows.isEmpty()) {
            return rows.getFirst();
        }
        byte[] fromS3 = copyFromS3(key);
        if (fromS3 != null) {
            save(key, fromS3);
        }
        return fromS3;
    }

    @Override
    public void delete(String key) {
        jdbc.update("DELETE FROM photo_files WHERE photo_key = ?", key);
        try {
            older.delete(key);
        } catch (RuntimeException e) {
            // The old copy may not exist, or S3 storage may not be running. The photo is gone from here either way.
            log.debug("Could not delete the S3 copy of {}: {}", key, e.getMessage());
        }
    }

    @Override
    public String temporaryLink(String key, Duration lifetime) {
        long expires = Instant.now().plus(lifetime).getEpochSecond();
        UriComponentsBuilder base = RequestContextHolder.getRequestAttributes() != null
                ? ServletUriComponentsBuilder.fromCurrentContextPath()
                : UriComponentsBuilder.newInstance();
        return base.path(PATH)
                .queryParam("key", key)
                .queryParam("expires", expires)
                .queryParam("sig", signature(key, expires))
                .encode()
                .toUriString();
    }

    /** True when the link hasn't run out and its signature is ours for this key and expiry. */
    public boolean isValid(String key, long expires, String sig) {
        if (key == null || sig == null || Instant.now().getEpochSecond() > expires) {
            return false;
        }
        return SecureTokens.sameHash(signature(key, expires), sig);
    }

    private String signature(String key, long expires) {
        return SecureTokens.keyedHash(secret, "photo:" + key + ":" + expires);
    }

    private byte[] copyFromS3(String key) {
        try {
            return older.load(key);
        } catch (RuntimeException e) {
            log.warn("Photo {} is not in the database and S3 storage could not be read: {}", key, e.getMessage());
            return null;
        }
    }
}
