-- Lesson 21: when someone deletes their account we keep a nameless row (their old claims still
-- point at it, and the audit log must still add up), and write down when it was emptied.
ALTER TABLE claimants ADD COLUMN deleted_at TIMESTAMPTZ;
