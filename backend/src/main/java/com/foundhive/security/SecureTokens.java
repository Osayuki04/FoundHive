package com.foundhive.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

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

    /**
     * Lesson 10: letters and digits that can't be confused when typed from a poster: no 0/O, 1/l/I.
     */
    private static final String EASY_TO_READ = "23456789abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ";

    /**
     * Lesson 10: a short random code, like "k7Qm2xT9pa". Ten characters from 57 give about 58 bits:
     * far too many to guess, short enough for a QR code and a web address.
     */
    public static String newShortCode(int length) {
        StringBuilder code = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            code.append(EASY_TO_READ.charAt(RANDOM.nextInt(EASY_TO_READ.length())));
        }
        return code.toString();
    }

    /** Lesson 11: a random 6-digit code, like "042917". Leading zeros count. */
    public static String newSixDigitCode() {
        return "%06d".formatted(RANDOM.nextInt(1_000_000));
    }

    /**
     * Lesson 11: a "keyed hash" (HMAC-SHA256). Like {@link #hash}, but mixed with a secret key.
     *
     * <p>Why? A 6-digit code has only a million possible values. With a plain hash, anyone holding a
     * copy of the database could hash all million in under a second and read every code. With a key
     * they'd also need the key, which isn't in the database.
     */
    public static String keyedHash(String secretKey, String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Every Java has HmacSHA256", e);
        }
    }

    /**
     * Compares two hashes in a time that doesn't depend on where they first differ, so an attacker
     * can't learn the right answer one character at a time by timing us.
     */
    public static boolean sameHash(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
