-- Lesson 5: people who log in, and the one-time links that prove they own their email address.

CREATE TABLE users (
    id                UUID          PRIMARY KEY,
    version           BIGINT        NOT NULL,
    institution_id    UUID          NOT NULL REFERENCES institutions (id),
    email             VARCHAR(254)  NOT NULL,
    display_name      VARCHAR(80)   NOT NULL,
    -- Never the password itself: a BCrypt hash, like $2a$10$...
    password_hash     VARCHAR(100)  NOT NULL,
    role              VARCHAR(20)   NOT NULL,
    email_verified_at TIMESTAMPTZ,
    created_at        TIMESTAMPTZ   NOT NULL,
    CONSTRAINT users_email_unique UNIQUE (email),
    -- We always store emails in lowercase, so Sam@Mail.com and sam@mail.com are the same person.
    CONSTRAINT users_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT users_role_known CHECK (role IN ('OWNER', 'STAFF'))
);

CREATE INDEX users_institution_idx ON users (institution_id);

CREATE TABLE email_verifications (
    id         UUID          PRIMARY KEY,
    user_id    UUID          NOT NULL REFERENCES users (id),
    -- A SHA-256 hash of the code in the link, never the code itself.
    token_hash VARCHAR(64)   NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ   NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ   NOT NULL
);

CREATE INDEX email_verifications_user_idx ON email_verifications (user_id);
