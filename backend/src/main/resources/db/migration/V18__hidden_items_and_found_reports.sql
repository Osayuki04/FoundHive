-- 1. Hidden items: in the box, but not on the public list. Wallets, bank cards, IDs and phones
--    shouldn't be browsable by strangers; the owner describes what they lost instead (a lost report).
--    Documents are always hidden. Staff can hide anything else.
ALTER TABLE items ADD COLUMN hidden BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE items SET hidden = TRUE WHERE category = 'DOCUMENT';

-- 2. "I found something": a member of the public tells the place about something they found.
--    Staff log it as an item (LOGGED) or dismiss it. claimant_id becomes NULL if the person deletes
--    their account: the report itself is about a thing, not about them.
CREATE TABLE found_reports (
    id             UUID           PRIMARY KEY,
    version        BIGINT         NOT NULL,
    institution_id UUID           NOT NULL REFERENCES institutions (id),
    claimant_id    UUID           REFERENCES claimants (id),
    category       VARCHAR(20)    NOT NULL,
    description    VARCHAR(1000)  NOT NULL,
    date_found     DATE           NOT NULL,
    where_found    VARCHAR(200),
    handed_in      BOOLEAN        NOT NULL,
    status         VARCHAR(20)    NOT NULL CHECK (status IN ('OPEN', 'LOGGED', 'DISMISSED')),
    created_at     TIMESTAMPTZ    NOT NULL,
    closed_at      TIMESTAMPTZ
);
CREATE INDEX found_reports_institution_idx ON found_reports (institution_id, status, created_at DESC);
CREATE INDEX found_reports_claimant_idx ON found_reports (claimant_id);

-- Like every table: closed to Supabase's public data API (see V16).
ALTER TABLE found_reports ENABLE ROW LEVEL SECURITY;
