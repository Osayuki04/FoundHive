package com.foundhive.model;

import java.time.LocalDate;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/**
 * ID cards, passports, letters. Held for only 7 days, because people need them back quickly.
 */
@Entity
@DiscriminatorValue("DOCUMENT")
public class Document extends Item {

    private String documentType;
    private String ownerName;

    protected Document() {
    }

    public Document(String name, String description, LocalDate dateFound, String documentType, String ownerName) {
        super(name, description, dateFound);
        this.documentType = documentType;
        this.ownerName = ownerName;
    }

    @Override
    public String getCategory() {
        return "Document";
    }

    @Override
    public int getHoldingDays() {
        return 7;
    }

    public String getDocumentType() {
        return documentType;
    }

    public String getOwnerName() {
        return ownerName;
    }

    /** A passport or bank card isn't listed at all: its owner describes it instead. */
    @Override
    public boolean mustBeHidden() {
        return true;
    }

    /** Lesson 9: this photo is never shown to the public. */
    @Override
    public boolean photoCanBePublic() {
        return false;
    }
}
