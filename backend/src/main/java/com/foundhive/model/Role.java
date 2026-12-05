package com.foundhive.model;

/**
 * What a person is allowed to do inside their institution.
 *
 * <ul>
 *   <li>{@link #OWNER}: everything, including inviting and removing staff.</li>
 *   <li>{@link #STAFF}: the day-to-day work: adding items and handing them back.</li>
 * </ul>
 */
public enum Role {
    OWNER,
    STAFF
}
