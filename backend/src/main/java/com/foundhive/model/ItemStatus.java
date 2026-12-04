package com.foundhive.model;

/**
 * Where an item is in its life. More states (RETURNED, OVERDUE, DISPOSED) arrive in lesson 8.
 */
public enum ItemStatus {
    /** In the box, waiting for its owner. */
    HELD,
    /** Someone has claimed it. */
    CLAIMED
}
