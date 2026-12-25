package com.foundhive.model;

import java.time.LocalDate;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Anything that fits no other category. Held for 30 days.
 */
@Entity
@DiscriminatorValue("OTHER")
public class Other extends Item {

    private String kind;

    protected Other() {
    }

    public Other(String name, String description, LocalDate dateFound, String kind) {
        super(name, description, dateFound);
        this.kind = kind;
    }

    @Override
    public String getCategory() {
        return "Other";
    }

    @Override
    public int getHoldingDays() {
        return 30;
    }

    public String getKind() {
        return kind;
    }

    /** Matching also compares these words with lost reports. */
    @Override
    protected java.util.List<String> extraMatchTexts() {
        return java.util.stream.Stream.of(kind).filter(java.util.Objects::nonNull).toList();
    }
}
