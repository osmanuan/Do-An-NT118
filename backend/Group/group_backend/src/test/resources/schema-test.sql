CREATE SCHEMA IF NOT EXISTS grp;

CREATE TABLE IF NOT EXISTS grp.study_groups (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code           VARCHAR(8)   NOT NULL UNIQUE,
    owner_user_id  BIGINT       NOT NULL,
    name           VARCHAR(100) NOT NULL,
    description    VARCHAR(500) NOT NULL DEFAULT '',
    max_members    INTEGER      NOT NULL DEFAULT 50,
    password_hash  VARCHAR(100),
    created_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    deleted_at     TIMESTAMP WITH TIME ZONE
);

CREATE TABLE IF NOT EXISTS grp.group_members (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    group_id      BIGINT       NOT NULL,
    user_id       BIGINT       NOT NULL,
    display_name  VARCHAR(100) NOT NULL,
    role          VARCHAR(10)  NOT NULL DEFAULT 'MEMBER',
    joined_at     TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    UNIQUE (group_id, user_id)
);

CREATE TABLE IF NOT EXISTS grp.group_blocks (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    group_id    BIGINT       NOT NULL,
    user_id     BIGINT       NOT NULL,
    user_name   VARCHAR(100) NOT NULL,
    blocked_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    UNIQUE (group_id, user_id)
);

CREATE TABLE IF NOT EXISTS grp.group_messages (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    group_id        BIGINT        NOT NULL,
    sender_user_id  BIGINT        NOT NULL,
    sender_name     VARCHAR(100)  NOT NULL,
    content         VARCHAR(2000) NOT NULL,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);

ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS deleted_at       TIMESTAMP WITH TIME ZONE;
ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS attachment_name  VARCHAR(200);
ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS attachment_type  VARCHAR(100);
ALTER TABLE grp.group_messages ADD COLUMN IF NOT EXISTS attachment_size  INTEGER;

CREATE TABLE IF NOT EXISTS grp.group_message_files (
    message_id  BIGINT PRIMARY KEY,
    data        BYTEA NOT NULL
);
