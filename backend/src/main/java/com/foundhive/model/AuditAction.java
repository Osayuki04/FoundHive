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
    /** Old rows (lessons 3 to 7) only. Lesson 8 replaced it with ITEM_STATUS_CHANGED. */
    ITEM_CLAIMED,
    ITEM_UPDATED,
    ITEM_STATUS_CHANGED,
    ITEM_OVERDUE,
    ITEM_PHOTO_CHANGED,
    PUBLIC_CODE_CHANGED,
    CLAIM_SUBMITTED,
    CLAIM_APPROVED,
    CLAIM_REJECTED,
    CLAIM_WITHDRAWN,
    CLAIM_EXPIRED,
    ITEM_COLLECTED
}
