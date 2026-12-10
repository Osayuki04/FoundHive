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
 * Lesson 18: one phone that wants notifications, and whose phone it is.
 *
 * <p>Like a refresh token (lesson 11), it belongs to a member of staff <b>or</b> a claimant, never
 * both. If someone else logs in on the same phone, the token simply moves to them.
 */
@Entity
@Table(name = "push_tokens")
public class PushToken {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, unique = true, length = 200)
    private String token;

    private UUID userId;

    private UUID claimantId;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected PushToken() {
    }

    public PushToken(String token) {
        this.token = token;
    }

    /** This phone now belongs to this member of staff. */
    public void belongsToUser(UUID userId) {
        this.userId = userId;
        this.claimantId = null;
    }

    /** This phone now belongs to this claimant. */
    public void belongsToClaimant(UUID claimantId) {
        this.claimantId = claimantId;
        this.userId = null;
    }

    public String getToken() {
        return token;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getClaimantId() {
        return claimantId;
    }
}
