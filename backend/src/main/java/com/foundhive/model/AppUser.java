package com.foundhive.model;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

/**
 * A person who logs in to FoundHive: an institution's owner or one of its staff.
 *
 * <p>Called {@code AppUser}, not {@code User}, because Spring Security already has a class called
 * {@code User} and two classes with the same name are confusing.
 *
 * <p>Unlike {@link Item} and {@link Desk}, there is no {@code @TenantId} here. Logging in happens
 * <em>before</em> we know which institution someone belongs to, so the app must be able to find a
 * user by email across all institutions. Every other query on users filters by
 * {@code institutionId} by hand, and the tests check it.
 */
@Entity
@Table(name = "users")
public class AppUser {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Version
    private long version;

    @Column(name = "institution_id", nullable = false, updatable = false)
    private UUID institutionId;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 80)
    private String displayName;

    /** A BCrypt hash. The password itself is never stored anywhere. */
    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    private Instant emailVerifiedAt;

    private Instant disabledAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected AppUser() {
    }

    public AppUser(UUID institutionId, String email, String displayName, String passwordHash, Role role) {
        this.institutionId = institutionId;
        this.email = email;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public void markEmailVerified(Instant when) {
        if (emailVerifiedAt == null) {
            emailVerifiedAt = when;
        }
    }

    public void changeRole(Role newRole) {
        this.role = newRole;
    }

    /** Switches the account off. The row stays, so the audit log still knows who this was. */
    public void disable(Instant when) {
        if (disabledAt == null) {
            disabledAt = when;
        }
    }

    public boolean isEmailVerified() {
        return emailVerifiedAt != null;
    }

    public boolean isActive() {
        return disabledAt == null;
    }

    public UUID getId() {
        return id;
    }

    public long getVersion() {
        return version;
    }

    public UUID getInstitutionId() {
        return institutionId;
    }

    public String getEmail() {
        return email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
