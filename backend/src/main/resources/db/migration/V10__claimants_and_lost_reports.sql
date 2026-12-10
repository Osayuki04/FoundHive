-- Lesson 11: members of the public who lost something. They log in with a code sent to their email,
-- so there's no password column at all.
CREATE TABLE claimants (
    id            UUID          PRIMARY KEY,
    version       BIGINT        NOT NULL,
    email         VARCHAR(254)  NOT NULL UNIQUE,
    created_at    TIMESTAMPTZ   NOT NULL,
    last_login_at TIMESTAMPTZ
);

-- One-time 6-digit login codes. Only a keyed hash of the code is stored.
CREATE TABLE login_codes (
    id         UUID          PRIMARY KEY,
    email      VARCHAR(254)  NOT NULL,
    code_hash  VARCHAR(64)   NOT NULL,
    expires_at TIMESTAMPTZ   NOT NULL,
    attempts   INT           NOT NULL DEFAULT 0,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ   NOT NULL
);
CREATE INDEX login_codes_email_idx ON login_codes (email, created_at DESC);

-- A refresh token now belongs to a member of staff OR to a claimant: exactly one of the two.
ALTER TABLE refresh_tokens ALTER COLUMN user_id DROP NOT NULL;
ALTER TABLE refresh_tokens ADD COLUMN claimant_id UUID REFERENCES claimants (id);
ALTER TABLE refresh_tokens ADD CONSTRAINT refresh_tokens_one_owner
    CHECK ((user_id IS NULL) <> (claimant_id IS NULL));
CREATE INDEX refresh_tokens_claimant_idx ON refresh_tokens (claimant_id);

-- "I lost something here." Belongs to one institution, like items.
CREATE TABLE lost_reports (
    id             UUID           PRIMARY KEY,
    version        BIGINT         NOT NULL,
    institution_id UUID           NOT NULL REFERENCES institutions (id),
    claimant_id    UUID           NOT NULL REFERENCES claimants (id),
    category       VARCHAR(20)    NOT NULL,
    description    VARCHAR(1000)  NOT NULL,
    date_lost      DATE           NOT NULL,
    where_lost     VARCHAR(200),
    status         VARCHAR(20)    NOT NULL CHECK (status IN ('OPEN', 'CLOSED')),
    created_at     TIMESTAMPTZ    NOT NULL,
    closed_at      TIMESTAMPTZ
);
CREATE INDEX lost_reports_institution_idx ON lost_reports (institution_id, status, date_lost);
CREATE INDEX lost_reports_claimant_idx ON lost_reports (claimant_id);

-- Which reports we've already emailed about which items, so nobody gets the same email twice.
CREATE TABLE report_matches (
    report_id  UUID         NOT NULL REFERENCES lost_reports (id),
    item_id    UUID         NOT NULL REFERENCES items (id),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    PRIMARY KEY (report_id, item_id)
);
