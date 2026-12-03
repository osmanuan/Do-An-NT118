-- ==============================================================
-- Migration v6: Study service — heartbeat, optimistic lock, closed_reason
--
-- Ap dung cho DB studyy_dtb sau khi PR #15 da duoc merge mot phan.
-- Chay bang role co quyen ALTER tren schema study (postgres hoac studyy_app).
--
--   sudo -u postgres psql -d studyy_dtb -f migrate_v6_study.sql
--
-- Script nay IDEMPOTENT: chay lai nhieu lan khong loi.
-- ==============================================================

CREATE SCHEMA IF NOT EXISTS study;

-- --------------------------------------------------------------
-- 1. Bang co ban (neu chua co)
-- --------------------------------------------------------------
CREATE TABLE IF NOT EXISTS study.study_sessions (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    activity_type VARCHAR(30) NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'WAITING',

    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    ended_at TIMESTAMPTZ,

    total_active_seconds BIGINT NOT NULL DEFAULT 0,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS study.study_session_segments (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    session_id BIGINT NOT NULL,

    started_at TIMESTAMPTZ NOT NULL,

    ended_at TIMESTAMPTZ,

    duration_seconds BIGINT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- --------------------------------------------------------------
-- 2. Cot moi: optimistic locking + heartbeat + ly do dong phien
-- --------------------------------------------------------------

-- @Version: chan hai request dong thoi ghi de len nhau.
ALTER TABLE study.study_sessions
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE study.study_session_segments
    ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

-- Moc client con song. NULL voi du lieu cu (client chua gui heartbeat);
-- service se dung started_at cua segment lam moc thay the.
ALTER TABLE study.study_sessions
    ADD COLUMN IF NOT EXISTS last_heartbeat_at TIMESTAMPTZ;

-- Duong nao da dong phien: MANUAL / LOGOUT / STALE.
ALTER TABLE study.study_sessions
    ADD COLUMN IF NOT EXISTS closed_reason VARCHAR(20);

-- Ly do dong tung segment (cung bo gia tri).
ALTER TABLE study.study_session_segments
    ADD COLUMN IF NOT EXISTS close_reason VARCHAR(20);

-- --------------------------------------------------------------
-- 3. Rang buoc (them rieng de chay lai duoc)
-- --------------------------------------------------------------
DO $$
BEGIN

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'chk_study_sessions_activity_type'
    ) THEN
        ALTER TABLE study.study_sessions
            ADD CONSTRAINT chk_study_sessions_activity_type
            CHECK (activity_type IN (
                'OUTSIDE_STUDY', 'FLASHCARD', 'TEST', 'GROUP_STUDY'
            ));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'chk_study_sessions_status'
    ) THEN
        ALTER TABLE study.study_sessions
            ADD CONSTRAINT chk_study_sessions_status
            CHECK (status IN (
                'WAITING', 'STUDYING', 'PAUSED', 'COMPLETED', 'CANCELLED'
            ));
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'chk_study_sessions_total_active_seconds'
    ) THEN
        ALTER TABLE study.study_sessions
            ADD CONSTRAINT chk_study_sessions_total_active_seconds
            CHECK (total_active_seconds >= 0);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'chk_study_sessions_time'
    ) THEN
        ALTER TABLE study.study_sessions
            ADD CONSTRAINT chk_study_sessions_time
            CHECK (ended_at IS NULL OR ended_at >= started_at);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'chk_study_sessions_finished_status'
    ) THEN
        ALTER TABLE study.study_sessions
            ADD CONSTRAINT chk_study_sessions_finished_status
            CHECK (
                (status IN ('COMPLETED', 'CANCELLED') AND ended_at IS NOT NULL)
                OR
                (status IN ('WAITING', 'STUDYING', 'PAUSED') AND ended_at IS NULL)
            );
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'chk_study_sessions_closed_reason'
    ) THEN
        ALTER TABLE study.study_sessions
            ADD CONSTRAINT chk_study_sessions_closed_reason
            CHECK (
                closed_reason IS NULL
                OR closed_reason IN ('MANUAL', 'LOGOUT', 'STALE')
            );
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'chk_study_session_segments_duration'
    ) THEN
        ALTER TABLE study.study_session_segments
            ADD CONSTRAINT chk_study_session_segments_duration
            CHECK (duration_seconds IS NULL OR duration_seconds >= 0);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'chk_study_session_segments_time'
    ) THEN
        ALTER TABLE study.study_session_segments
            ADD CONSTRAINT chk_study_session_segments_time
            CHECK (ended_at IS NULL OR ended_at >= started_at);
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'chk_study_session_segments_state'
    ) THEN
        ALTER TABLE study.study_session_segments
            ADD CONSTRAINT chk_study_session_segments_state
            CHECK (
                (ended_at IS NULL AND duration_seconds IS NULL)
                OR
                (ended_at IS NOT NULL AND duration_seconds IS NOT NULL)
            );
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'chk_study_session_segments_close_reason'
    ) THEN
        ALTER TABLE study.study_session_segments
            ADD CONSTRAINT chk_study_session_segments_close_reason
            CHECK (
                close_reason IS NULL
                OR close_reason IN ('MANUAL', 'LOGOUT', 'STALE')
            );
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
         WHERE conname = 'fk_study_session_segments_session'
    ) THEN
        ALTER TABLE study.study_session_segments
            ADD CONSTRAINT fk_study_session_segments_session
            FOREIGN KEY (session_id)
            REFERENCES study.study_sessions(id)
            ON DELETE CASCADE;
    END IF;

END
$$;

-- --------------------------------------------------------------
-- 4. Index
-- --------------------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_study_sessions_user_id
    ON study.study_sessions(user_id);

CREATE INDEX IF NOT EXISTS idx_study_sessions_user_started_at
    ON study.study_sessions(user_id, started_at);

CREATE INDEX IF NOT EXISTS idx_study_sessions_activity_type
    ON study.study_sessions(activity_type);

CREATE INDEX IF NOT EXISTS idx_study_segments_session_id
    ON study.study_session_segments(session_id);

CREATE INDEX IF NOT EXISTS idx_study_segments_started_at
    ON study.study_session_segments(started_at);

-- Job quet phien treo: chi quet cac phien dang STUDYING.
CREATE INDEX IF NOT EXISTS idx_study_sessions_studying_heartbeat
    ON study.study_sessions(last_heartbeat_at)
    WHERE status = 'STUDYING';

-- Moi user chi co toi da 1 phien chua ket thuc
CREATE UNIQUE INDEX IF NOT EXISTS uq_study_sessions_one_active_per_user
    ON study.study_sessions(user_id)
    WHERE status IN ('WAITING', 'STUDYING', 'PAUSED');

-- Moi phien chi co toi da 1 segment dang mo
CREATE UNIQUE INDEX IF NOT EXISTS uq_study_segments_one_open_per_session
    ON study.study_session_segments(session_id)
    WHERE ended_at IS NULL;

-- --------------------------------------------------------------
-- 5. Quyen cho role app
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

-- --------------------------------------------------------------
-- 6. Kiem tra ket qua
-- --------------------------------------------------------------
SELECT column_name, data_type, is_nullable
  FROM information_schema.columns
 WHERE table_schema = 'study'
   AND table_name = 'study_sessions'
 ORDER BY ordinal_position;
