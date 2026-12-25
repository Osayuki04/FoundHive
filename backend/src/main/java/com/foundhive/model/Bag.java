package com.foundhive.model;

import java.time.LocalDate;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Backpacks, handbags, sports bags. Held for 60 days.
 */
@Entity
@DiscriminatorValue("BAG")
public class Bag extends Item {

    private String brand;
    private String colour;
    private String contentsDescription;

    protected Bag() {
    }

    public Bag(String name, String description, LocalDate dateFound, String brand, String colour, String contentsDescription) {
        super(name, description, dateFound);
        this.brand = brand;
        this.colour = colour;
        this.contentsDescription = contentsDescription;
    }

    @Override
    public String getCategory() {
        return "Bag";
    }

    @Override
    public int getHoldingDays() {
        return 60;
    }

    public String getBrand() {
        return brand;
    }

    public String getColour() {
        return colour;
    }

    public String getContentsDescription() {
        return contentsDescription;
    }

    /** Matching also compares these words with lost reports. */
    @Override
    protected java.util.List<String> extraMatchTexts() {
        return java.util.stream.Stream.of(colour, brand).filter(java.util.Objects::nonNull).toList();
    }
}
