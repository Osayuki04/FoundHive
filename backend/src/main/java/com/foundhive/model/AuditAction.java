package com.foundhive.model;

/**
 * The things we write down in the audit log.
 */
public enum AuditAction {
    INSTITUTION_CREATED,
    INSTITUTION_RENAMED,
    EMAIL_VERIFIED,
    LOGGED_IN,
    STAFF_INVITED,
    INVITATION_ACCEPTED,
    STAFF_ROLE_CHANGED,
    STAFF_REMOVED,
    ITEM_ADDED,
    ITEM_CLAIMED
}
