-- ==============================================================
-- Migration v10: Study service - anh mat truoc/mat sau cua the flashcard
--
--   sudo -u postgres psql -d studyy_dtb -f migrate_v10_flashcard_images.sql
--
-- IDEMPOTENT. Can migrate_v9_flashcards.sql da chay.
-- Anh luu truc tiep trong DB (toi da 1 MB moi anh, kiem tra o service).
-- ==============================================================

CREATE TABLE IF NOT EXISTS study.flashcard_images (

    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    card_id BIGINT NOT NULL
        REFERENCES study.flashcards(id) ON DELETE CASCADE,

    side VARCHAR(5) NOT NULL,

    content_type VARCHAR(30) NOT NULL,

    data BYTEA NOT NULL,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uq_flashcard_images UNIQUE (card_id, side),

    CONSTRAINT chk_flashcard_images_side
    CHECK ( side IN ('FRONT', 'BACK') )
);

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
