-- ==============================================================
-- Migration v7: Study service - muc tieu hoc tap (study_goals)
--
--   sudo -u postgres psql -d studyy_dtb -f migrate_v7_study_goals.sql
--
-- IDEMPOTENT: chay lai nhieu lan khong loi. Chi them bang moi,
-- khong dong vao du lieu cu.
-- ==============================================================

CREATE SCHEMA IF NOT EXISTS study;

CREATE TABLE IF NOT EXISTS study.study_goals (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    version BIGINT NOT NULL DEFAULT 0,

    -- ID user tu Authentication Service (khong co FK cross-service)
    user_id BIGINT NOT NULL,

    -- DAILY: mot ngay cu the (goal_date). WEEKLY: lap theo thu (weekday).
    scope VARCHAR(10) NOT NULL,

    goal_date DATE,

    -- 1 = thu 2 ... 7 = chu nhat
    weekday SMALLINT,

    goal_type VARCHAR(30) NOT NULL,

    target_seconds BIGINT NOT NULL DEFAULT 0,

    target_count INTEGER NOT NULL DEFAULT 0,

    repeat_in_day BOOLEAN NOT NULL DEFAULT FALSE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_study_goals_scope
    CHECK ( scope IN ('DAILY', 'WEEKLY') ),

    CONSTRAINT chk_study_goals_type
    CHECK ( goal_type IN ('OUTSIDE_STUDY', 'FLASHCARD', 'TEST') ),

    CONSTRAINT chk_study_goals_target
    CHECK ( target_seconds >= 0 AND target_count >= 0 ),

    CONSTRAINT chk_study_goals_weekday
    CHECK ( weekday IS NULL OR weekday BETWEEN 1 AND 7 ),

    -- DAILY chi co ngay; WEEKLY chi co thu
    CONSTRAINT chk_study_goals_scope_fields
    CHECK (
        (scope = 'DAILY'  AND goal_date IS NOT NULL AND weekday IS NULL)
        OR
        (scope = 'WEEKLY' AND weekday IS NOT NULL AND goal_date IS NULL)
    )
);

-- Cot ngay/thu co the NULL nen UNIQUE thuong khong du: dung index mot phan.
CREATE UNIQUE INDEX IF NOT EXISTS uq_study_goals_daily
    ON study.study_goals(user_id, goal_date, goal_type)
    WHERE scope = 'DAILY';

CREATE UNIQUE INDEX IF NOT EXISTS uq_study_goals_weekly
    ON study.study_goals(user_id, weekday, goal_type)
    WHERE scope = 'WEEKLY';

CREATE INDEX IF NOT EXISTS idx_study_goals_user_date
    ON study.study_goals(user_id, goal_date);

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'studyy_app') THEN
        GRANT USAGE ON SCHEMA study TO studyy_app;
        GRANT SELECT, INSERT, UPDATE, DELETE
            ON ALL TABLES IN SCHEMA study TO studyy_app;
        GRANT USAGE, SELECT
            ON ALL SEQUENCES IN SCHEMA study TO studyy_app;
    END IF;
END
$$;
