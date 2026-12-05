package com.foundhive.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Makes the random codes we put in emails and refresh tokens, and the hashes we store instead.
 *
 * <p>Why SHA-256 here, but BCrypt for passwords? A password is chosen by a person, so it's short and
 * guessable: BCrypt is slow on purpose so guessing takes forever. These codes are 32 random bytes:
 * nobody can guess them, so a fast hash is enough. We still hash them, so a copy of the database
 * contains no working links.
 */
public final class SecureTokens {

    private static final SecureRandom RANDOM = new SecureRandom();

    private SecureTokens() {
    }

    /** 32 random bytes as text that is safe in a web address, like "Xq3v...". */
    public static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** The SHA-256 hash of a token, as 64 hex characters. This is what goes in the database. */
    public static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java has SHA-256", e);
        }
    }
}
