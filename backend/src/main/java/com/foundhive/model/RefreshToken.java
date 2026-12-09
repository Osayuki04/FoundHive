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
 * A long-lived token the app swaps for a fresh access token when the short one runs out.
 *
 * <p>Each refresh token can be used <b>once</b>. Using it gives you a new one (this is called
 * rotation). All tokens that came from the same login share a {@code familyId}.
 *
 * <p>{@code @Version} matters here: if two requests try to use the same token at the same moment,
 * only one of them can mark it used (the same trick as claiming an item in lesson 3).
 */
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Version
    private long version;

    /** A member of staff's token has a userId... */
    @Column(updatable = false)
    private UUID userId;

    /** ...a claimant's token (lesson 11) has a claimantId instead. Never both. */
    @Column(updatable = false)
    private UUID claimantId;

    @Column(nullable = false, updatable = false)
    private UUID familyId;

    @Column(nullable = false, updatable = false, length = 64)
    private String tokenHash;

    @Column(nullable = false, updatable = false)
    private Instant expiresAt;

    private Instant usedAt;

    private Instant revokedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected RefreshToken() {
    }

    public RefreshToken(UUID userId, UUID familyId, String tokenHash, Instant expiresAt) {
        this.userId = userId;
        this.familyId = familyId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    /** Lesson 11: a refresh token for a member of the public. */
    public static RefreshToken forClaimant(UUID claimantId, UUID familyId, String tokenHash, Instant expiresAt) {
        RefreshToken token = new RefreshToken(null, familyId, tokenHash, expiresAt);
        token.claimantId = claimantId;
        return token;
    }

    public boolean isForClaimant() {
        return claimantId != null;
    }

    public UUID getClaimantId() {
        return claimantId;
    }

    public boolean isUsed() {
        return usedAt != null;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpired(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public void markUsed(Instant when) {
        this.usedAt = when;
    }

    public void revoke(Instant when) {
        if (revokedAt == null) {
            revokedAt = when;
        }
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getFamilyId() {
        return familyId;
    }
}
