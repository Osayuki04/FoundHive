-- Lesson 6: long-lived "refresh" tokens. Each one can be swapped once for a new pair of tokens.

CREATE TABLE refresh_tokens (
    id         UUID          PRIMARY KEY,
    version    BIGINT        NOT NULL,
    user_id    UUID          NOT NULL REFERENCES users (id),
    -- Every token made from the same login shares a family, so we can end the whole login at once.
    family_id  UUID          NOT NULL,
    token_hash VARCHAR(64)   NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ   NOT NULL,
    used_at    TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ   NOT NULL
);

CREATE INDEX refresh_tokens_user_idx ON refresh_tokens (user_id);
CREATE INDEX refresh_tokens_family_idx ON refresh_tokens (family_id);
