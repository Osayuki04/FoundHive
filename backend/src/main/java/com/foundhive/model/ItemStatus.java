package com.foundhive.model;

/**
 * Where an item is in its life.
 *
 * <pre>
 *            (lesson 12: claim approved)
 *   HELD ─────────────────────────────▶ CLAIMED ──(picked up)──▶ RETURNED
 *    │  ▲                                  │
 *    │  └──────(pickup never happened)─────┘
 *    │
 *    ├──(owner walks in, staff hand it back)──▶ RETURNED
 *    │
 *    ├──(nightly job, due date passed)──▶ OVERDUE ──▶ RETURNED, DISPOSED or DONATED
 *    │
 *    └──(held or overdue)──▶ HANDED_TO_POLICE
 * </pre>
 *
 * RETURNED, DISPOSED, DONATED and HANDED_TO_POLICE are the end: nothing happens to the item after that.
 */
public enum ItemStatus {
    /** In the box, waiting for its owner. */
    HELD,
    /** Kept past its due date. Staff decide what happens next. */
    OVERDUE,
    /** A claim was approved; waiting for the owner to pick it up (lesson 12). */
    CLAIMED,
    /** Back with its owner. */
    RETURNED,
    /** Thrown away or destroyed (for example an expired bus pass). */
    DISPOSED,
    /** Given to charity. */
    DONATED,
    /** Given to the police: passports, bank cards, anything that should go to them. */
    HANDED_TO_POLICE;

    /** True for the statuses where the item is still physically in the box. */
    public boolean isInTheBox() {
        return this == HELD || this == OVERDUE || this == CLAIMED;
    }

    /** True for the end statuses. */
    public boolean isFinal() {
        return this == RETURNED || this == DISPOSED || this == DONATED || this == HANDED_TO_POLICE;
    }
}
