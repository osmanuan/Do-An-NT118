-- StudyY Group Backend: schema v1
-- Nhom hoc, thanh vien, chan, tin nhan. Khong co FK sang bang cua service khac:
-- user_id den tu JWT cua Authentication.

CREATE SCHEMA IF NOT EXISTS grp;

CREATE TABLE IF NOT EXISTS grp.study_groups (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code           VARCHAR(8)   NOT NULL UNIQUE,   -- ma moi, dung de chia se
    owner_user_id  BIGINT       NOT NULL,
    name           VARCHAR(100) NOT NULL,
    description    VARCHAR(500) NOT NULL DEFAULT '',
    max_members    INTEGER      NOT NULL DEFAULT 50 CHECK (max_members BETWEEN 2 AND 500),
    password_hash  VARCHAR(100),                   -- NULL = nhom cong khai
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at     TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS grp.group_members (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    group_id      BIGINT       NOT NULL REFERENCES grp.study_groups (id) ON DELETE CASCADE,
    user_id       BIGINT       NOT NULL,
    display_name  VARCHAR(100) NOT NULL,
    role          VARCHAR(10)  NOT NULL DEFAULT 'MEMBER' CHECK (role IN ('OWNER', 'MEMBER')),
    joined_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (group_id, user_id)
);
CREATE INDEX IF NOT EXISTS idx_group_members_user ON grp.group_members (user_id);

CREATE TABLE IF NOT EXISTS grp.group_blocks (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    group_id    BIGINT       NOT NULL REFERENCES grp.study_groups (id) ON DELETE CASCADE,
    user_id     BIGINT       NOT NULL,
    user_name   VARCHAR(100) NOT NULL,
    blocked_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (group_id, user_id)
);

CREATE TABLE IF NOT EXISTS grp.group_messages (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    group_id        BIGINT        NOT NULL REFERENCES grp.study_groups (id) ON DELETE CASCADE,
    sender_user_id  BIGINT        NOT NULL,
    sender_name     VARCHAR(100)  NOT NULL,
    content         VARCHAR(2000) NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_group_messages_group ON grp.group_messages (group_id, id);

-- Thu hoi tin nhan va gui file (xem migrate_v2_message_files.sql)
ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS deleted_at       TIMESTAMPTZ;
ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS attachment_name  VARCHAR(200);
ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS attachment_type  VARCHAR(100);
ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS attachment_size  INTEGER;

CREATE TABLE IF NOT EXISTS grp.group_message_files (
    message_id  BIGINT PRIMARY KEY REFERENCES grp.group_messages (id) ON DELETE CASCADE,
    data        BYTEA  NOT NULL
);
