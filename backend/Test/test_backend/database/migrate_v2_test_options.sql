-- =====================================================================
-- StudyY Test Backend - migration v2: test options
-- Idempotent: safe to run more than once.
-- =====================================================================

ALTER TABLE test.tests
    ADD COLUMN IF NOT EXISTS shuffle_questions BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE test.tests
    ADD COLUMN IF NOT EXISTS shuffle_answers BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE test.tests
    ADD COLUMN IF NOT EXISTS show_results BOOLEAN NOT NULL DEFAULT TRUE;
