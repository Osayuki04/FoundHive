CREATE TABLE desks (
    id             UUID          PRIMARY KEY,
    version        BIGINT        NOT NULL,
    institution_id UUID          NOT NULL REFERENCES institutions (id),
    name           VARCHAR(80)   NOT NULL,
    opening_hours  VARCHAR(120),
    created_at     TIMESTAMPTZ   NOT NULL
);
