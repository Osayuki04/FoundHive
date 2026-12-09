-- Lesson 12: "This is mine." A claim is one person's request for one item, with their proof.
CREATE TABLE claims (
    id                UUID           PRIMARY KEY,
    version           BIGINT         NOT NULL,
    institution_id    UUID           NOT NULL REFERENCES institutions (id),
    item_id           UUID           NOT NULL REFERENCES items (id),
    claimant_id       UUID           NOT NULL REFERENCES claimants (id),
    -- A copy of the item's name, so "my claims" can show it without opening another institution's items.
    item_name         VARCHAR(120)   NOT NULL,
    status            VARCHAR(20)    NOT NULL CHECK (status IN
                          ('SUBMITTED', 'APPROVED', 'REJECTED', 'WITHDRAWN', 'COLLECTED', 'EXPIRED')),

    -- Their answers. Emptied ("redacted") 90 days after the claim ends: we keep no personal data
    -- longer than we need it.
    full_name         VARCHAR(120),
    phone             VARCHAR(40),
    description       VARCHAR(2000),
    date_lost         DATE,
    where_lost        VARCHAR(200),

    -- The decision.
    decided_by        UUID           REFERENCES users (id),
    decided_at        TIMESTAMPTZ,
    decision_reason   VARCHAR(500),

    -- Collecting the item.
    pickup_code_hash  VARCHAR(64),
    pickup_by         TIMESTAMPTZ,
    collected_by      UUID           REFERENCES users (id),
    collected_at      TIMESTAMPTZ,

    created_at        TIMESTAMPTZ    NOT NULL,
    closed_at         TIMESTAMPTZ,
    redacted_at       TIMESTAMPTZ,

    -- One claim per person per item. Changed your mind? Withdraw, and ask at the desk.
    CONSTRAINT claims_one_per_person UNIQUE (item_id, claimant_id)
);

-- A "partial unique index": among APPROVED claims, each item can appear only once. Two staff
-- approving two different claims for the same item at the same moment can't both succeed.
CREATE UNIQUE INDEX claims_one_approved_per_item ON claims (item_id) WHERE status = 'APPROVED';

CREATE INDEX claims_institution_idx ON claims (institution_id, status, created_at);
CREATE INDEX claims_claimant_idx ON claims (claimant_id);
CREATE INDEX claims_pickup_idx ON claims (pickup_code_hash) WHERE pickup_code_hash IS NOT NULL;
