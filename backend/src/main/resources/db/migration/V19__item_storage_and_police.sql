-- 1. Where an item is kept: the desk people collect it from, and the exact spot ("Drawer 2").
ALTER TABLE items ADD COLUMN desk_id UUID REFERENCES desks (id);
ALTER TABLE items ADD COLUMN stored_at VARCHAR(100);

-- 2. A new end: handed to the police (passports, bank cards, anything that should go to them).
ALTER TABLE items DROP CONSTRAINT items_status_check;
ALTER TABLE items ADD CONSTRAINT items_status_check
    CHECK (status IN ('HELD', 'OVERDUE', 'CLAIMED', 'RETURNED', 'DISPOSED', 'DONATED', 'HANDED_TO_POLICE'));
