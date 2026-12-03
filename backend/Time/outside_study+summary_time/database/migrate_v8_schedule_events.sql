-- ==============================================================
-- Migration v8: Study service - su kien lich (schedule_events)
--
--   sudo -u postgres psql -d studyy_dtb -f migrate_v8_schedule_events.sql
--
-- IDEMPOTENT: chay lai nhieu lan khong loi. Chi them bang moi,
-- khong dong vao du lieu cu.
-- ==============================================================

CREATE SCHEMA IF NOT EXISTS study;

CREATE TABLE IF NOT EXISTS study.schedule_events (

    -- UUID do client sinh de PUT lap lai la idempotent
    id UUID PRIMARY KEY,

    version BIGINT NOT NULL DEFAULT 0,

    -- ID user tu Authentication Service (khong co FK cross-service)
    user_id BIGINT NOT NULL,

    title VARCHAR(200) NOT NULL,

    note VARCHAR(2000),

    start_at TIMESTAMPTZ NOT NULL,

    end_at TIMESTAMPTZ NOT NULL,

    color_key INTEGER NOT NULL DEFAULT 0,

    recurrence VARCHAR(10) NOT NULL DEFAULT 'NONE',

    -- Danh sach thu "1,3,5" (1 = thu 2 ... 7 = chu nhat); rong khi khong CUSTOM
    weekdays VARCHAR(20) NOT NULL DEFAULT '',

    reminder_minutes INTEGER,

    -- APP: tao trong app. DEVICE: doc tu lich may. GOOGLE: de danh cho sau.
    source VARCHAR(10) NOT NULL DEFAULT 'APP',

    -- ID su kien trong CalendarProvider (DEVICE)
    external_id VARCHAR(128),

    -- Xoa mem de lan dong bo sau biet ma go
    deleted_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_schedule_events_recurrence
    CHECK ( recurrence IN ('NONE', 'DAILY', 'WEEKLY', 'CUSTOM') ),

    CONSTRAINT chk_schedule_events_source
    CHECK ( source IN ('APP', 'DEVICE', 'GOOGLE') ),

    CONSTRAINT chk_schedule_events_range
    CHECK ( end_at > start_at )
);

-- external_id co the NULL nen UNIQUE thuong khong du: dung index mot phan.
CREATE UNIQUE INDEX IF NOT EXISTS uq_schedule_events_external
    ON study.schedule_events(user_id, source, external_id)
    WHERE external_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_schedule_events_user_start
    ON study.schedule_events(user_id, start_at)
    WHERE deleted_at IS NULL;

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
