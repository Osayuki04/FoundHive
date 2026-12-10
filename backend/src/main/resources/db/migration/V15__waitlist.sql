-- People who want FoundHive at their institution before it opens to everyone. Filled in from the
-- website's "Join the waitlist" form. Not tied to an institution yet, so there's no tenant column.
CREATE TABLE waitlist_signups (
    id                UUID          PRIMARY KEY,
    email             VARCHAR(254)  NOT NULL UNIQUE,   -- always stored in lower case
    name              VARCHAR(100)  NOT NULL,
    institution_name  VARCHAR(150)  NOT NULL,
    institution_kind  VARCHAR(20)   NOT NULL,
    created_at        TIMESTAMPTZ   NOT NULL
);
