-- LIEN local PostgreSQL + PostGIS initialization script
-- Runs automatically once when the PostgreSQL volume is first created.
-- Creates isolated schemas and least-privilege roles per domain service
-- to enforce service data ownership (no cross-service writes or direct joins).

CREATE EXTENSION IF NOT EXISTS postgis;

DO $$
DECLARE
    svc text;
    services text[] := ARRAY[
        'identity',
        'partner',
        'ride',
        'delivery',
        'grocery',
        'dispatch',
        'location',
        'pricing',
        'payment',
        'notification'
    ];
    role_name text;
BEGIN
    FOREACH svc IN ARRAY services LOOP
        role_name := 'lien_' || svc;

        -- Create schema owned by the admin initially, then grant exclusively to its service role
        EXECUTE format('CREATE SCHEMA IF NOT EXISTS %I', svc);

        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = role_name) THEN
            EXECUTE format('CREATE ROLE %I LOGIN PASSWORD %L', role_name, 'dev_' || svc || '_local_only');
        END IF;

        EXECUTE format('REVOKE ALL ON SCHEMA %I FROM PUBLIC', svc);
        EXECUTE format('GRANT USAGE, CREATE ON SCHEMA %I TO %I', svc, role_name);
        EXECUTE format('ALTER ROLE %I SET search_path TO %I, public', role_name, svc);
    END LOOP;
END
$$;

-- Restrict default public schema usage for safety
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
