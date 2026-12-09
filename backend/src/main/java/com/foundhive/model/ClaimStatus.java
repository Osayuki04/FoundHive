package com.foundhive.model;

/**
 * Lesson 12: the life of a claim.
 *
 * <pre>
 *  SUBMITTED ──approve──> APPROVED ──picked up──> COLLECTED
 *      │                     │
 *      ├──reject──> REJECTED ├──not picked up in 7 days──> EXPIRED
 *      └──withdraw──> WITHDRAWN <──withdraw──┘
 * </pre>
 */
public enum ClaimStatus {
    SUBMITTED, APPROVED, REJECTED, WITHDRAWN, COLLECTED, EXPIRED;

    /** Still waiting for something: a decision, or a pickup. */
    public boolean isOpen() {
        return this == SUBMITTED || this == APPROVED;
    }
}
