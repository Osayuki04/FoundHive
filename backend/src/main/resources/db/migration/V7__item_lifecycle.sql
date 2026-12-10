-- Lesson 8: what staff need to manage items properly.

-- 1. Private details: things only staff can see, used later to check claims (lesson 12).
ALTER TABLE items ADD COLUMN private_details VARCHAR(1000);

-- 2. The due date is now stored, so staff can change it (for example "keep this one longer").
--    Items that already exist get the same date as before: date found + the category's holding days.
ALTER TABLE items ADD COLUMN due_date DATE;
UPDATE items SET due_date = date_found + CASE category
    WHEN 'DOCUMENT'    THEN 7
    WHEN 'BAG'         THEN 60
    WHEN 'ELECTRONICS' THEN 90
    WHEN 'JEWELLERY'   THEN 90
    ELSE 30
END;
ALTER TABLE items ALTER COLUMN due_date SET NOT NULL;
ALTER TABLE items ADD CONSTRAINT items_due_after_found CHECK (due_date >= date_found);

-- 3. Who added it, and the last status change: when, and a short note ("handed to owner at desk").
ALTER TABLE items ADD COLUMN added_by UUID REFERENCES users (id);
ALTER TABLE items ADD COLUMN status_changed_at TIMESTAMPTZ;
ALTER TABLE items ADD COLUMN status_note VARCHAR(500);

-- 4. More statuses. See ItemStatus.java for what each one means.
ALTER TABLE items DROP CONSTRAINT items_status_check;
ALTER TABLE items ADD CONSTRAINT items_status_check
    CHECK (status IN ('HELD', 'OVERDUE', 'CLAIMED', 'RETURNED', 'DISPOSED', 'DONATED'));

-- The nightly job asks "which held items are past their due date?" across every institution.
-- A partial index only contains HELD rows, so it stays small.
CREATE INDEX items_held_due_date_idx ON items (due_date) WHERE status = 'HELD';
