-- ==============================================================
-- Migration v11: Study service - ngay cu the cho su kien lap CUSTOM
--
--   sudo -u postgres psql -d studyy_dtb -f migrate_v11_schedule_custom_dates.sql
--
-- IDEMPOTENT: chay lai nhieu lan khong loi. Chi them cot moi, cac dong cu
-- nhan gia tri '' (khong chon ngay cu the, van lap theo cot weekdays).
-- ==============================================================

ALTER TABLE study.schedule_events
    ADD COLUMN IF NOT EXISTS custom_dates TEXT NOT NULL DEFAULT '';

COMMENT ON COLUMN study.schedule_events.custom_dates IS
    'Cac ngay cu the dang "2026-11-20,2026-12-03"; rong khi khong dung';
