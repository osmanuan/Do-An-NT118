-- ==============================================================
-- Migration v2: Group service - thu hoi tin nhan va gui file trong chat nhom
--
--   sudo -u postgres psql -d studyy_dtb -f migrate_v2_message_files.sql
--   (hoac chay bang role ung dung de bang thuoc studyy_app)
--
-- IDEMPOTENT. Can schema.sql da chay.
-- File luu truc tiep trong DB (toi da 5 MB moi file, kiem tra o service), tach bang rieng
-- de danh sach tin nhan khong phai doc noi dung file.
-- ==============================================================

ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS deleted_at       TIMESTAMPTZ;
ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS attachment_name  VARCHAR(200);
ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS attachment_type  VARCHAR(100);
ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS attachment_size  INTEGER;

CREATE TABLE IF NOT EXISTS grp.group_message_files (
    message_id  BIGINT PRIMARY KEY REFERENCES grp.group_messages (id) ON DELETE CASCADE,
    data        BYTEA  NOT NULL
);

-- Role ung dung can quyen tren bang moi (chay bang postgres thi bang thuoc postgres).
DO
$$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'studyy_app') THEN
        GRANT USAGE ON SCHEMA grp TO studyy_app;
        GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA grp TO studyy_app;
        GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA grp TO studyy_app;
    END IF;
END
$$;
