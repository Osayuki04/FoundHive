package com.foundhive.model;

import java.time.LocalDate;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * House keys, car keys, key cards. Held for 30 days.
 */
@Entity
@DiscriminatorValue("KEYS")
public class Keys extends Item {

    private int numberOfKeys;
    private boolean hasKeyring;

    protected Keys() {
    }

    public Keys(String name, String description, LocalDate dateFound, int numberOfKeys, boolean hasKeyring) {
        super(name, description, dateFound);
        if (numberOfKeys < 1) {
            throw new IllegalArgumentException("Number of keys must be at least 1");
        }
        this.numberOfKeys = numberOfKeys;
        this.hasKeyring = hasKeyring;
    }

    @Override
    public String getCategory() {
        return "Keys";
    }

    @Override
    public int getHoldingDays() {
        return 30;
    }

    public int getNumberOfKeys() {
        return numberOfKeys;
    }

    public boolean hasKeyring() {
        return hasKeyring;
    }
}
