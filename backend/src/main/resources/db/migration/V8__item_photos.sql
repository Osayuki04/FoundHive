-- Lesson 9: one photo per item.
-- The picture itself lives in file storage (S3). The database only keeps its "key": the file's name there.
ALTER TABLE items ADD COLUMN photo_key VARCHAR(300);

-- Can members of the public see the photo (lesson 10)? Off unless staff switch it on.
ALTER TABLE items ADD COLUMN photo_public BOOLEAN NOT NULL DEFAULT FALSE;
