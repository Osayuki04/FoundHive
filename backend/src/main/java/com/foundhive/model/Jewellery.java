package com.foundhive.model;

import java.time.LocalDate;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Rings, necklaces, watches. Held for 90 days.
 */
@Entity
@DiscriminatorValue("JEWELLERY")
public class Jewellery extends Item {

    private String material;
    private int estimatedValue;

    protected Jewellery() {
    }

    public Jewellery(String name, String description, LocalDate dateFound, String material, int estimatedValue) {
        super(name, description, dateFound);
        if (estimatedValue < 0) {
            throw new IllegalArgumentException("Estimated value cannot be negative");
        }
        this.material = material;
        this.estimatedValue = estimatedValue;
    }

    @Override
    public String getCategory() {
        return "Jewellery";
    }

    @Override
    public int getHoldingDays() {
        return 90;
    }

    public String getMaterial() {
        return material;
    }

    public int getEstimatedValue() {
        return estimatedValue;
    }

    /** Lesson 9: this photo is never shown to the public. */
    @Override
    public boolean photoCanBePublic() {
        return false;
    }

    /** Matching also compares these words with lost reports. */
    @Override
    protected java.util.List<String> extraMatchTexts() {
        return java.util.stream.Stream.of(material).filter(java.util.Objects::nonNull).toList();
    }
}
