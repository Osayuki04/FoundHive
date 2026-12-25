package com.foundhive.model;

import java.time.LocalDate;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * Phones, laptops, chargers. Held for 90 days.
 */
@Entity
@DiscriminatorValue("ELECTRONICS")
public class Electronics extends Item {

    private String brand;
    private String serialNumber;

    protected Electronics() {
    }

    public Electronics(String name, String description, LocalDate dateFound, String brand, String serialNumber) {
        super(name, description, dateFound);
        this.brand = brand;
        this.serialNumber = serialNumber;
    }

    @Override
    public String getCategory() {
        return "Electronics";
    }

    @Override
    public int getHoldingDays() {
        return 90;
    }

    public String getBrand() {
        return brand;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    /** Lesson 9: this photo is never shown to the public. */
    @Override
    public boolean photoCanBePublic() {
        return false;
    }

    /** Matching also compares these words with lost reports. */
    @Override
    protected java.util.List<String> extraMatchTexts() {
        return java.util.stream.Stream.of(brand).filter(java.util.Objects::nonNull).toList();
    }
}
