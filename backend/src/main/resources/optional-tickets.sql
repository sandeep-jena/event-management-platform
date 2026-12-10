-- Idempotent, data-preserving adjustment for existing PostgreSQL databases.
ALTER TABLE IF EXISTS participant_registrations
    ALTER COLUMN ticket_category_id DROP NOT NULL;
