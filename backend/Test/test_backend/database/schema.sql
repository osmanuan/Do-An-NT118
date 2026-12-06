-- =====================================================================
-- StudyY Test Backend
-- Initial schema / migration v1
--
-- Scope:
--   * Multiple-choice tests only.
--   * Exactly one correct option per question.
--   * Publishing makes a test public automatically.
--   * Each test has a fixed duration.
--   * Results record question counts, not score/points.
--
-- Service boundary:
--   owner_user_id and user_id come from Authentication/JWT.
--   There is intentionally NO cross-service foreign key to auth tables.
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS test;


-- =====================================================================
-- 1. TESTS
-- =====================================================================

CREATE TABLE IF NOT EXISTS test.tests (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    owner_user_id BIGINT NOT NULL,

    -- Public identifier used for search/share.
    code VARCHAR(16) NOT NULL UNIQUE,

    title VARCHAR(200) NOT NULL,

    description VARCHAR(2000) NOT NULL,

    -- Time allowed for one attempt.
    duration_seconds INTEGER NOT NULL,

    -- Current number of questions.
    -- Backend updates this in the same transaction when questions change.
    question_count INTEGER NOT NULL DEFAULT 0,

    -- DRAFT is still being edited.
    -- PUBLISHED means public. There is no PRIVATE/UNLISTED mode.
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',

    published_at TIMESTAMPTZ,

    shuffle_questions BOOLEAN NOT NULL DEFAULT FALSE,

    shuffle_answers BOOLEAN NOT NULL DEFAULT FALSE,

    show_results BOOLEAN NOT NULL DEFAULT TRUE,

    -- Soft delete preserves historical attempts/reviews.
    deleted_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Optimistic locking for concurrent edits.
    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT chk_tests_title
        CHECK (BTRIM(title) <> ''),

    CONSTRAINT chk_tests_description
        CHECK (BTRIM(description) <> ''),

    CONSTRAINT chk_tests_duration
        CHECK (duration_seconds > 0),

    CONSTRAINT chk_tests_question_count
        CHECK (question_count >= 0),

    CONSTRAINT chk_tests_status
        CHECK (status IN ('DRAFT', 'PUBLISHED')),

    CONSTRAINT chk_tests_publish_state
        CHECK (
            (status = 'DRAFT' AND published_at IS NULL)
            OR
            (status = 'PUBLISHED' AND published_at IS NOT NULL)
        )
);

CREATE INDEX IF NOT EXISTS idx_tests_owner
    ON test.tests(owner_user_id);

CREATE INDEX IF NOT EXISTS idx_tests_public_created
    ON test.tests(created_at DESC)
    WHERE status = 'PUBLISHED' AND deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_tests_title_lower
    ON test.tests(LOWER(title));


-- =====================================================================
-- 2. TEST QUESTIONS
-- =====================================================================

CREATE TABLE IF NOT EXISTS test.test_questions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    test_id BIGINT NOT NULL,

    question_order INTEGER NOT NULL,

    content TEXT NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_test_questions_test
        FOREIGN KEY (test_id)
        REFERENCES test.tests(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_test_questions_order
        CHECK (question_order > 0),

    CONSTRAINT chk_test_questions_content
        CHECK (BTRIM(content) <> ''),

    CONSTRAINT uq_test_question_order
        UNIQUE (test_id, question_order)
);

CREATE INDEX IF NOT EXISTS idx_test_questions_test
    ON test.test_questions(test_id);


-- =====================================================================
-- 3. TEST QUESTION OPTIONS
-- =====================================================================

CREATE TABLE IF NOT EXISTS test.test_question_options (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    question_id BIGINT NOT NULL,

    option_order INTEGER NOT NULL,

    content TEXT NOT NULL,

    is_correct BOOLEAN NOT NULL DEFAULT FALSE,

    CONSTRAINT fk_test_options_question
        FOREIGN KEY (question_id)
        REFERENCES test.test_questions(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_test_options_order
        CHECK (option_order > 0),

    CONSTRAINT chk_test_options_content
        CHECK (BTRIM(content) <> ''),

    CONSTRAINT uq_test_option_order
        UNIQUE (question_id, option_order),

    -- Supports a composite FK from attempt answers so an answer
    -- cannot select an option belonging to another question.
    CONSTRAINT uq_test_option_id_question
        UNIQUE (id, question_id)
);

CREATE INDEX IF NOT EXISTS idx_test_options_question
    ON test.test_question_options(question_id);

-- Database guarantees AT MOST one correct option.
-- Publish service will additionally require:
--   * at least 2 options
--   * exactly 1 correct option
CREATE UNIQUE INDEX IF NOT EXISTS uq_one_correct_option_per_question
    ON test.test_question_options(question_id)
    WHERE is_correct = TRUE;


-- =====================================================================
-- 4. TEST ATTEMPTS
-- =====================================================================

CREATE TABLE IF NOT EXISTS test.test_attempts (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    test_id BIGINT NOT NULL,

    user_id BIGINT NOT NULL,

    -- 1 = first attempt, 2 = retry, ...
    attempt_no INTEGER NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS',

    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    expires_at TIMESTAMPTZ NOT NULL,

    submitted_at TIMESTAMPTZ,

    -- USER_SUBMITTED or TIME_EXPIRED.
    closed_reason VARCHAR(30),

    -- Snapshot at attempt start so history stays correct even if
    -- the test is edited later.
    total_questions INTEGER NOT NULL,

    -- NULL while IN_PROGRESS; filled when submitted/expired.
    correct_count INTEGER,

    CONSTRAINT fk_test_attempts_test
        FOREIGN KEY (test_id)
        REFERENCES test.tests(id)
        ON DELETE RESTRICT,

    CONSTRAINT chk_test_attempts_attempt_no
        CHECK (attempt_no > 0),

    CONSTRAINT chk_test_attempts_status
        CHECK (status IN ('IN_PROGRESS', 'SUBMITTED')),

    CONSTRAINT chk_test_attempts_expiry
        CHECK (expires_at > started_at),

    CONSTRAINT chk_test_attempts_total_questions
        CHECK (total_questions > 0),

    CONSTRAINT chk_test_attempts_correct_count
        CHECK (
            correct_count IS NULL
            OR (
                correct_count >= 0
                AND correct_count <= total_questions
            )
        ),

    CONSTRAINT chk_test_attempts_closed_reason
        CHECK (
            closed_reason IS NULL
            OR closed_reason IN ('USER_SUBMITTED', 'TIME_EXPIRED')
        ),

    CONSTRAINT chk_test_attempts_submission_state
        CHECK (
            (
                status = 'IN_PROGRESS'
                AND submitted_at IS NULL
                AND closed_reason IS NULL
                AND correct_count IS NULL
            )
            OR
            (
                status = 'SUBMITTED'
                AND submitted_at IS NOT NULL
                AND closed_reason IS NOT NULL
                AND correct_count IS NOT NULL
            )
        ),

    CONSTRAINT uq_test_attempt_number
        UNIQUE (test_id, user_id, attempt_no)
);

CREATE INDEX IF NOT EXISTS idx_test_attempts_user
    ON test.test_attempts(user_id, started_at DESC);

CREATE INDEX IF NOT EXISTS idx_test_attempts_test
    ON test.test_attempts(test_id, started_at DESC);

-- Resume an active attempt instead of accidentally creating two.
CREATE UNIQUE INDEX IF NOT EXISTS uq_test_attempt_active
    ON test.test_attempts(test_id, user_id)
    WHERE status = 'IN_PROGRESS';


-- =====================================================================
-- 5. TEST ATTEMPT ANSWERS
-- =====================================================================

CREATE TABLE IF NOT EXISTS test.test_attempt_answers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    attempt_id BIGINT NOT NULL,

    question_id BIGINT NOT NULL,

    selected_option_id BIGINT NOT NULL,

    -- NULL while doing the test. Filled during submit/timeout.
    is_correct BOOLEAN,

    answered_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_attempt_answers_attempt
        FOREIGN KEY (attempt_id)
        REFERENCES test.test_attempts(id)
        ON DELETE CASCADE,

    -- RESTRICT preserves review history.
    CONSTRAINT fk_attempt_answers_question
        FOREIGN KEY (question_id)
        REFERENCES test.test_questions(id)
        ON DELETE RESTRICT,

    -- Prevent selecting an option from another question.
    CONSTRAINT fk_attempt_answers_selected_option
        FOREIGN KEY (selected_option_id, question_id)
        REFERENCES test.test_question_options(id, question_id)
        ON DELETE RESTRICT,

    -- One saved answer per question in one attempt.
    CONSTRAINT uq_attempt_question_answer
        UNIQUE (attempt_id, question_id)
);

CREATE INDEX IF NOT EXISTS idx_attempt_answers_attempt
    ON test.test_attempt_answers(attempt_id);

CREATE INDEX IF NOT EXISTS idx_attempt_answers_review
    ON test.test_attempt_answers(attempt_id, is_correct);


-- =====================================================================
-- Result values computed by API, not stored as score fields:
--
-- wrong_count  = total_questions - correct_count
-- correct_rate = correct_count * 100.0 / total_questions
-- wrong_rate   = wrong_count   * 100.0 / total_questions
-- =====================================================================
