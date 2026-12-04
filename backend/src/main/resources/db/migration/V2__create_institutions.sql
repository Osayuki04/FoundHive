-- Lesson 4: institutions, and every item belongs to one.

CREATE TABLE institutions (
    id         UUID          PRIMARY KEY,
    version    BIGINT        NOT NULL,
    name       VARCHAR(120)  NOT NULL,
    slug       VARCHAR(60)   NOT NULL,
    created_at TIMESTAMPTZ   NOT NULL,

    CONSTRAINT institutions_slug_unique UNIQUE (slug),
    CONSTRAINT institutions_slug_format CHECK (slug ~ '^[a-z0-9]+(-[a-z0-9]+)*$')
);

-- Items saved before this lesson (your practice items) need an owner.
-- If there are any, put them in a "Demo box" institution.
INSERT INTO institutions (id, version, name, slug, created_at)
SELECT gen_random_uuid(), 0, 'Demo box', 'demo', now()
WHERE EXISTS (SELECT 1 FROM items);

-- 1. Add the column, empty for now.
ALTER TABLE items ADD COLUMN institution_id UUID;

-- 2. Give the old items to the demo institution.
UPDATE items SET institution_id = (SELECT id FROM institutions WHERE slug = 'demo');

-- 3. From now on, every item MUST have an institution, and it must be a real one.
ALTER TABLE items ALTER COLUMN institution_id SET NOT NULL;
ALTER TABLE items ADD CONSTRAINT items_institution_fk
    FOREIGN KEY (institution_id) REFERENCES institutions (id);

-- Every item query now starts with "WHERE institution_id = ?", so the index starts with it too.
DROP INDEX items_status_date_found_idx;
CREATE INDEX items_institution_status_date_found_idx ON items (institution_id, status, date_found DESC);
