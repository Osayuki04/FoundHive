package com.foundhive.model;

import java.time.Instant;
import java.util.UUID;

import com.foundhive.security.SecureTokens;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

/**
 * An organisation that runs its own lost and found box: a university, a gym, a hotel...
 *
 * <p>Every item belongs to exactly one institution. Institutions never see each other's items.
 */
@Entity
@Table(name = "institutions")
public class Institution {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Version
    private long version;

    @Column(nullable = false, length = 120)
    private String name;

    /**
     * The short, readable name used in web addresses, like "wlv-library".
     */
    @Column(nullable = false, unique = true, length = 60)
    private String slug;

    /**
     * Lesson 10: the random code inside the institution's QR code. Members of the public use it
     * instead of the slug.
     */
    @Column(nullable = false, unique = true, length = 16)
    private String publicCode;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Institution() {
    }

    public Institution(String name, String slug) {
        this.name = name;
        this.slug = slug;
        this.publicCode = SecureTokens.newShortCode(10);
    }

    /** Lesson 10: a new code. Old posters stop working (useful if a code was misused). */
    public void changePublicCode() {
        this.publicCode = SecureTokens.newShortCode(10);
    }

    public String getPublicCode() {
        return publicCode;
    }

    public void rename(String newName) {
        this.name = newName;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
