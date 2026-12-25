package com.foundhive.model;

import java.time.LocalDate;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Umbrellas, glasses, water bottles. Held for 30 days.
 */
@Entity
@DiscriminatorValue("ACCESSORY")
public class Accessory extends Item {

    private String accessoryType;
    private String colour;

    protected Accessory() {
    }

    public Accessory(String name, String description, LocalDate dateFound, String accessoryType, String colour) {
        super(name, description, dateFound);
        this.accessoryType = accessoryType;
        this.colour = colour;
    }

    @Override
    public String getCategory() {
        return "Accessory";
    }

    @Override
    public int getHoldingDays() {
        return 30;
    }

    public String getAccessoryType() {
        return accessoryType;
    }

    public String getColour() {
        return colour;
    }

    /** Matching also compares these words with lost reports. */
    @Override
    protected java.util.List<String> extraMatchTexts() {
        return java.util.stream.Stream.of(colour, accessoryType).filter(java.util.Objects::nonNull).toList();
    }
}
