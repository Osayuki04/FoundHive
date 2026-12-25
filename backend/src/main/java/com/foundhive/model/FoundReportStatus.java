package com.foundhive.model;

/**
 * Where a "found something" report is: waiting for staff (OPEN), turned into an item in the box
 * (LOGGED), or dismissed (DISMISSED: a duplicate, or the thing never turned up).
 */
public enum FoundReportStatus {
    OPEN, LOGGED, DISMISSED
}
