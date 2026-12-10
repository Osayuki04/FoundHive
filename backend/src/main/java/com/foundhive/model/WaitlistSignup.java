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
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

/** One person who joined the waitlist from the website. */
@Entity
@Table(name = "waitlist_signups")
public class WaitlistSignup {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 150)
    private String institutionName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InstitutionKind institutionKind;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected WaitlistSignup() {
    }

    public WaitlistSignup(String email, String name, String institutionName, InstitutionKind institutionKind) {
        this.email = email;
        this.name = name;
        this.institutionName = institutionName;
        this.institutionKind = institutionKind;
    }

    public String getEmail() {
        return email;
    }

    public String getName() {
        return name;
    }

    public String getInstitutionName() {
        return institutionName;
    }

    public InstitutionKind getInstitutionKind() {
        return institutionKind;
    }
}
