-- Lesson 18: the "addresses" of phones that want notifications. Expo gives each app install a token
-- like ExponentPushToken[xxxxxxxxxxxxxxxxxxxxxx]. A token belongs to a member of staff OR a claimant.
CREATE TABLE push_tokens (
    id           UUID          PRIMARY KEY,
    token        VARCHAR(200)  NOT NULL UNIQUE,
    user_id      UUID          REFERENCES users (id),
    claimant_id  UUID          REFERENCES claimants (id),
    created_at   TIMESTAMPTZ   NOT NULL,
    CONSTRAINT push_tokens_one_owner CHECK ((user_id IS NULL) <> (claimant_id IS NULL))
);
CREATE INDEX push_tokens_user_idx ON push_tokens (user_id);
CREATE INDEX push_tokens_claimant_idx ON push_tokens (claimant_id);
