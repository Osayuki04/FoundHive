package com.foundhive.storage;

import java.time.Duration;

/**
 * Lesson 9: somewhere to keep photo files. Like {@code EmailSender} in lesson 5, the rest of the app
 * only knows this interface, so tests or a different storage company can swap the real one out.
 */
public interface PhotoStorage {

    /** Saves the bytes under this key (the file's name in storage). */
    void save(String key, byte[] jpeg);

    /** @return the photo's bytes, or null if there is no file under this key */
    byte[] load(String key);

    /** Deletes the file. Deleting a file that isn't there is fine. */
    void delete(String key);

    /**
     * A link anyone can open, for a short time, to see this one photo. Nobody needs to log in to
     * storage: the link itself carries a signature that proves we allowed it.
     */
    String temporaryLink(String key, Duration lifetime);
}
