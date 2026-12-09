package com.foundhive.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

/**
 * Lesson 11: a 6-digit code we emailed to someone so they can log in.
 *
 * <p>Six digits is only a million possibilities, so three rules keep it safe: it expires after ten
 * minutes, it dies after {@value #MAX_ATTEMPTS} wrong guesses, and it works once.
 */
@Entity
@Table(name = "login_codes")
public class LoginCode {

    public static final int MAX_ATTEMPTS = 5;

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false, length = 254)
    private String email;

    @Column(nullable = false, updatable = false, length = 64)
    private String codeHash;

    @Column(nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private int attempts;

    private Instant usedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected LoginCode() {
    }

    public LoginCode(String email, String codeHash, Instant expiresAt) {
        this.email = email;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
    }

    /** Can this code still be tried? */
    public boolean isUsable(Instant now) {
        return usedAt == null && attempts < MAX_ATTEMPTS && now.isBefore(expiresAt);
    }

    public void countWrongGuess() {
        attempts++;
    }

    public void markUsed(Instant when) {
        this.usedAt = when;
    }

    public String getCodeHash() {
        return codeHash;
    }
}
