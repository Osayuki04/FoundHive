package com.foundhive.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

/**
 * Lesson 11: a member of the public: someone who lost something.
 *
 * <p>Not an {@link AppUser}: they don't work anywhere, have no role and no password. One claimant can
 * look in many institutions' boxes (the gym and the library), so there's no institution here either.
 */
@Entity
@Table(name = "claimants")
public class Claimant {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Version
    private long version;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant lastLoginAt;

    protected Claimant() {
    }

    public Claimant(String email) {
        this.email = email;
    }

    public void loggedIn(Instant when) {
        this.lastLoginAt = when;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }
}
