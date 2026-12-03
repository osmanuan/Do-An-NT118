-- ==============================================================
-- Schema day du cho Study Service (DB: studyy_dtb, schema: study)
--
-- Day la ban chuan (trang thai sau migration v6). Tren production
-- DUNG chay file nay khi DB da co du lieu — chay migrate_v6_study.sql
-- (idempotent) de nang cap. File nay dung cho DB moi hoan toan.
--
--   sudo -u postgres psql -d studyy_dtb -f scheme.sql
-- ==============================================================

CREATE SCHEMA IF NOT EXISTS study;

-- --------------------------------------------------------------
-- Phien hoc
-- --------------------------------------------------------------
CREATE TABLE IF NOT EXISTS study.study_sessions (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    -- Optimistic locking: chan 2 request dong thoi ghi de nhau
    version BIGINT NOT NULL DEFAULT 0,

    -- ID user lay tu Authentication Service (khong co FK cross-service)
    user_id BIGINT NOT NULL,

    activity_type VARCHAR(30) NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'WAITING',

    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    ended_at TIMESTAMPTZ,

    -- Cache doi soat; nguon su that la tong duration_seconds cua segment
    total_active_seconds BIGINT NOT NULL DEFAULT 0,

    -- Lan cuoi client con song (heartbeat). NULL = client chua gui.
    last_heartbeat_at TIMESTAMPTZ,

    -- MANUAL / LOGOUT / STALE
    closed_reason VARCHAR(20),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,


    CONSTRAINT chk_study_sessions_activity_type
    CHECK (
        activity_type IN (
            'OUTSIDE_STUDY',
            'FLASHCARD',
            'TEST',
            'GROUP_STUDY'
            )
    ),

    CONSTRAINT chk_study_sessions_status
    CHECK (
        status IN (
            'WAITING',
            'STUDYING',
            'PAUSED',
            'COMPLETED',
            'CANCELLED'
        )
    ),

    CONSTRAINT chk_study_sessions_total_active_seconds
    CHECK ( total_active_seconds >= 0 ),

    CONSTRAINT chk_study_sessions_closed_reason
    CHECK (
        closed_reason IS NULL
        OR closed_reason IN ('MANUAL', 'LOGOUT', 'STALE')
    ),

    CONSTRAINT chk_study_sessions_time
    CHECK (
              ended_at IS NULL
              OR ended_at >= started_at
          ),

    CONSTRAINT chk_study_sessions_finished_status
    CHECK (
    (
    status IN ('COMPLETED', 'CANCELLED')
    AND ended_at IS NOT NULL )
        OR (
    status IN ('WAITING', 'STUDYING', 'PAUSED')
    AND ended_at IS NULL
        )
    )
);

-- --------------------------------------------------------------
-- Segment hoc (moi doan STUDYING lien tuc)
-- --------------------------------------------------------------
CREATE TABLE IF NOT EXISTS study.study_session_segments (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    version BIGINT NOT NULL DEFAULT 0,

    session_id BIGINT NOT NULL,

    started_at TIMESTAMPTZ NOT NULL,

    ended_at TIMESTAMPTZ,

    -- Giay, lam tron den giay gan nhat (Math.round)
    duration_seconds BIGINT,

    -- MANUAL / LOGOUT / STALE
    close_reason VARCHAR(20),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,


    CONSTRAINT fk_study_session_segments_session
    FOREIGN KEY (session_id)
    REFERENCES study.study_sessions(id)
    ON DELETE CASCADE,


    CONSTRAINT chk_study_session_segments_time
    CHECK (
              ended_at IS NULL
              OR ended_at >= started_at
          ),

    CONSTRAINT chk_study_session_segments_duration
    CHECK (
              duration_seconds IS NULL
              OR duration_seconds >= 0
          ),

    CONSTRAINT chk_study_session_segments_close_reason
    CHECK (
              close_reason IS NULL
              OR close_reason IN ('MANUAL', 'LOGOUT', 'STALE')
          ),

    CONSTRAINT chk_study_session_segments_state
    CHECK ( (
        ended_at IS NULL
        AND duration_seconds IS NULL
        )
            OR (
        ended_at IS NOT NULL
        AND duration_seconds IS NOT NULL
            )
        )
);

-- --------------------------------------------------------------
-- Index
-- --------------------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_study_sessions_user_id
    ON study.study_sessions(user_id);

CREATE INDEX IF NOT EXISTS idx_study_sessions_user_started_at
    ON study.study_sessions(user_id, started_at);

CREATE INDEX IF NOT EXISTS idx_study_sessions_activity_type
    ON study.study_sessions(activity_type);

-- Job quet phien treo chi quan tam phien STUDYING
CREATE INDEX IF NOT EXISTS idx_study_sessions_studying_heartbeat
    ON study.study_sessions(last_heartbeat_at)
    WHERE status = 'STUDYING';

CREATE INDEX IF NOT EXISTS idx_study_segments_session_id
    ON study.study_session_segments(session_id);

CREATE INDEX IF NOT EXISTS idx_study_segments_started_at
    ON study.study_session_segments(started_at);


-- Mot user chi co toi da 1 phien chua ket thuc
CREATE UNIQUE INDEX IF NOT EXISTS uq_study_sessions_one_active_per_user
    ON study.study_sessions(user_id)
    WHERE status IN (
    'WAITING',
    'STUDYING',
    'PAUSED'
    );

-- Mot session chi co toi da 1 segment dang chay
CREATE UNIQUE INDEX IF NOT EXISTS uq_study_segments_one_open_per_session
    ON study.study_session_segments(session_id)
    WHERE ended_at IS NULL;

-- --------------------------------------------------------------
-- Muc tieu hoc tap (migration v7)
-- --------------------------------------------------------------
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

-- --------------------------------------------------------------
-- Su kien lich (migration v8)
-- --------------------------------------------------------------
CREATE TABLE IF NOT EXISTS study.schedule_events (

    id UUID PRIMARY KEY,

    version BIGINT NOT NULL DEFAULT 0,

    user_id BIGINT NOT NULL,

    title VARCHAR(200) NOT NULL,

    note VARCHAR(2000),

    start_at TIMESTAMPTZ NOT NULL,

    end_at TIMESTAMPTZ NOT NULL,

    color_key INTEGER NOT NULL DEFAULT 0,

    recurrence VARCHAR(10) NOT NULL DEFAULT 'NONE',

    -- "1,3,5" (1 = thu 2 ... 7 = chu nhat); rong khi khong CUSTOM
    weekdays VARCHAR(20) NOT NULL DEFAULT '',

    -- "2026-11-20,2026-12-03" (migration v11); rong khi khong chon ngay cu the
    custom_dates TEXT NOT NULL DEFAULT '',

    reminder_minutes INTEGER,

    -- APP: tao trong app. DEVICE: doc tu lich may. GOOGLE: de danh cho sau.
    source VARCHAR(10) NOT NULL DEFAULT 'APP',

    external_id VARCHAR(128),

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

CREATE UNIQUE INDEX IF NOT EXISTS uq_schedule_events_external
    ON study.schedule_events(user_id, source, external_id)
    WHERE external_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_schedule_events_user_start
    ON study.schedule_events(user_id, start_at)
    WHERE deleted_at IS NULL;

-- --------------------------------------------------------------
-- Quyen cho role ung dung
-- --------------------------------------------------------------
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
