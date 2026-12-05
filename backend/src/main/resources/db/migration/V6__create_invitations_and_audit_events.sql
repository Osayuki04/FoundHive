-- Lesson 7: inviting staff, removing them, and a log of who did what.

-- A removed staff member is switched off, not deleted, so the audit log still knows who they were.
ALTER TABLE users ADD COLUMN disabled_at TIMESTAMPTZ;

CREATE TABLE invitations (
    id             UUID          PRIMARY KEY,
    version        BIGINT        NOT NULL,
    institution_id UUID          NOT NULL REFERENCES institutions (id),
    email          VARCHAR(254)  NOT NULL,
    role           VARCHAR(20)   NOT NULL,
    token_hash     VARCHAR(64)   NOT NULL UNIQUE,
    invited_by     UUID          NOT NULL REFERENCES users (id),
    expires_at     TIMESTAMPTZ   NOT NULL,
    accepted_at    TIMESTAMPTZ,
    revoked_at     TIMESTAMPTZ,
    created_at     TIMESTAMPTZ   NOT NULL,
    CONSTRAINT invitations_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT invitations_role_known CHECK (role IN ('OWNER', 'STAFF'))
);

CREATE INDEX invitations_institution_idx ON invitations (institution_id, created_at DESC);

CREATE TABLE audit_events (
    id             UUID          PRIMARY KEY,
    institution_id UUID          NOT NULL REFERENCES institutions (id),
    -- Who did it. Empty when nobody was logged in.
    actor_user_id  UUID          REFERENCES users (id),
    action         VARCHAR(50)   NOT NULL,
    target_type    VARCHAR(30),
    target_id      UUID,
    details        VARCHAR(500),
    occurred_at    TIMESTAMPTZ   NOT NULL
);

-- The log is always read one institution at a time, newest first.
CREATE INDEX audit_events_institution_idx ON audit_events (institution_id, occurred_at DESC);
