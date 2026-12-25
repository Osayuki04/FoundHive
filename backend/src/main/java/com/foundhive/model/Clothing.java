package com.foundhive.model;

import java.time.LocalDate;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Coats, jumpers, scarves. Held for 30 days.
 */
@Entity
@DiscriminatorValue("CLOTHING")
public class Clothing extends Item {

    private String size;
    private String colour;

    protected Clothing() {
    }

    public Clothing(String name, String description, LocalDate dateFound, String size, String colour) {
        super(name, description, dateFound);
        this.size = size;
        this.colour = colour;
    }

    @Override
    public String getCategory() {
        return "Clothing";
    }

    @Override
    public int getHoldingDays() {
        return 30;
    }

    public String getSize() {
        return size;
    }

    public String getColour() {
        return colour;
    }

    /** Matching also compares these words with lost reports. */
    @Override
    protected java.util.List<String> extraMatchTexts() {
        return java.util.stream.Stream.of(colour).filter(java.util.Objects::nonNull).toList();
    }
}
