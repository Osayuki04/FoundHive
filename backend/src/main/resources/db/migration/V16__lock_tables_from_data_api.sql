-- Only the FoundHive backend reads and writes these tables. On Supabase, the public schema is also served by the
-- Data API to anyone holding the publishable key, so close that door:
--   1. Row-level security on, with no policies: the Data API roles (anon, authenticated) see no rows.
--      The backend connects as the tables' owner, which RLS does not apply to, so it is unaffected.
--   2. Take away the Data API roles' table rights, now and for tables made later.
-- On plain Postgres (local Docker, tests) the Supabase roles don't exist and step 2 is skipped.
-- New tables in later migrations need their own ENABLE ROW LEVEL SECURITY.
-- Flyway's own history table is skipped: Flyway holds it locked while this runs. On Supabase it is locked once by hand:
--   ALTER TABLE public.flyway_schema_history ENABLE ROW LEVEL SECURITY;
--   REVOKE ALL ON public.flyway_schema_history FROM anon, authenticated;

DO $$
DECLARE
    t record;
BEGIN
    FOR t IN SELECT tablename FROM pg_tables WHERE schemaname = 'public' AND tablename <> 'flyway_schema_history' LOOP
        EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY', t.tablename);
    END LOOP;

    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'anon')
       AND EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'authenticated') THEN
        FOR t IN SELECT tablename FROM pg_tables WHERE schemaname = 'public' AND tablename <> 'flyway_schema_history' LOOP
            EXECUTE format('REVOKE ALL ON public.%I FROM anon, authenticated', t.tablename);
        END LOOP;
        REVOKE ALL ON ALL SEQUENCES IN SCHEMA public FROM anon, authenticated;
        EXECUTE format('ALTER DEFAULT PRIVILEGES FOR ROLE %I IN SCHEMA public REVOKE ALL ON TABLES FROM anon, authenticated', current_user);
        EXECUTE format('ALTER DEFAULT PRIVILEGES FOR ROLE %I IN SCHEMA public REVOKE ALL ON SEQUENCES FROM anon, authenticated', current_user);
    END IF;
END $$;
