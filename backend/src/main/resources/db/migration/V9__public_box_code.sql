-- Lesson 10: the code printed inside each institution's QR code, like /b/k7Qm2xT9pa.
-- It's random on purpose: the slug ("city-gym") is easy to guess, the code isn't, and the code can be
-- changed (a new poster) without changing the slug that staff use.
ALTER TABLE institutions ADD COLUMN public_code VARCHAR(16);

-- Existing institutions need a code too. md5(random()) gives 32 random-looking hex characters; we
-- keep 12. The app makes nicer codes for new institutions.
UPDATE institutions SET public_code = substr(md5(random()::text || id::text), 1, 12);

ALTER TABLE institutions ALTER COLUMN public_code SET NOT NULL;
ALTER TABLE institutions ADD CONSTRAINT institutions_public_code_key UNIQUE (public_code);
