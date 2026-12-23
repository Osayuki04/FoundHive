-- Photos can live in the database itself (foundhive.storage.kind: database), so a phone only has to reach
-- the API to see them. One row per photo, under the same key items.photo_key already holds.
CREATE TABLE photo_files (
    photo_key  VARCHAR(300) PRIMARY KEY,
    jpeg       BYTEA        NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Only the backend reads it, as in V16. Default privileges from V16 already keep the Data API roles out.
ALTER TABLE photo_files ENABLE ROW LEVEL SECURITY;
