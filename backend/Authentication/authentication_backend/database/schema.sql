-- ==============================================================
-- StudyY Authentication Backend - Database schema (v8, TOTP + Google + passkeys)
-- Target: PostgreSQL 16
--
-- v2 thay the OTP qua SMS bang TOTP (RFC 6238) de tuong thich
-- Google Authenticator / Microsoft Authenticator / Authy.
-- Bang otp_challenges va password_reset_tokens cua v1 da bi loai bo.
--
-- v3 them trang quan tri: is_locked / locked_at / locked_reason va
-- bang admin_audit_log.
--
-- v4 them dang nhap Google: phone_number duoc phep NULL (tai khoan
-- Google phai lien ket so dien thoai sau khi dang nhap lan dau),
-- them google_sub / email / avatar_url.
--
-- v5 email tro thanh dinh danh dang nhap: dang nhap duoc bang email
-- hoac so dien thoai, nen email phai duy nhat (khong phan biet
-- hoa/thuong). Cot van cho phep NULL vi tai khoan cu va tai khoan
-- Google chua lien ket co the chua co email.
--
-- Chay: psql -U studyy_app -d studyy_dtb -f schema.sql
-- ==============================================================

CREATE TABLE IF NOT EXISTS users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    -- NULL khi tai khoan duoc tao bang Google va chua lien ket
    -- so dien thoai. UNIQUE van cho phep nhieu dong NULL.
    phone_number VARCHAR(20) UNIQUE,

    -- Dinh danh duy nhat cua tai khoan Google (claim "sub" trong ID token)
    google_sub VARCHAR(255),

    -- Email do Google tra ve (da duoc Google xac minh)
    email VARCHAR(255),

    avatar_url VARCHAR(512),

    -- Tai khoan Google khong co mat khau: cot nay NULL cho toi khi
    -- nguoi dung dat mat khau (khong bat buoc).
    password_hash VARCHAR(255),

    last_name VARCHAR(100) NOT NULL,

    first_name VARCHAR(100) NOT NULL,

    -- true sau khi nguoi dung xac nhan ma TOTP dau tien
    phone_verified BOOLEAN NOT NULL DEFAULT FALSE,

    -- Khoa bi mat TOTP, dang Base32 (160 bit = 20 byte = 32 ky tu)
    totp_secret VARCHAR(64),

    totp_enabled BOOLEAN NOT NULL DEFAULT FALSE,

    totp_confirmed_at TIMESTAMPTZ,

    -- Chống replay: buoc thoi gian (epoch / 30) da dung thanh cong gan nhat
    totp_last_used_step BIGINT,

    -- Chống brute-force ma 6 so
    totp_failed_attempts INT NOT NULL DEFAULT 0,

    totp_locked_until TIMESTAMPTZ,

    -- Khoa tai khoan boi quan tri vien (giu lai du lieu, khac voi xoa)
    is_locked BOOLEAN NOT NULL DEFAULT FALSE,

    locked_at TIMESTAMPTZ,

    locked_reason VARCHAR(255),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_user_totp_state
        CHECK (totp_enabled = FALSE OR totp_confirmed_at IS NOT NULL),

    CONSTRAINT chk_user_totp_attempts
        CHECK (totp_failed_attempts >= 0 AND totp_failed_attempts <= 5),

    -- Tai khoan phai co it nhat mot dinh danh dang nhap
    CONSTRAINT chk_user_has_identity
        CHECK (phone_number IS NOT NULL OR google_sub IS NOT NULL)
);

-- Mot tai khoan Google chi gan voi dung mot nguoi dung
CREATE UNIQUE INDEX IF NOT EXISTS uq_users_google_sub
    ON users (google_sub)
    WHERE google_sub IS NOT NULL;

-- Email la dinh danh dang nhap (tu v5): phai duy nhat, khong phan biet
-- hoa/thuong. Van cho phep NULL cho tai khoan cu / tai khoan Google chua
-- co email.
CREATE UNIQUE INDEX IF NOT EXISTS uq_users_email_lower
    ON users (lower(email))
    WHERE email IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_users_created_at
    ON users (created_at DESC);

CREATE INDEX IF NOT EXISTS idx_users_locked
    ON users (is_locked)
    WHERE is_locked = TRUE;


CREATE TABLE IF NOT EXISTS auth_sessions (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    -- SHA-256 hex cua refresh token, khong luu gia tri goc
    refresh_token_hash VARCHAR(64) NOT NULL UNIQUE,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    expires_at TIMESTAMPTZ NOT NULL,

    revoked_at TIMESTAMPTZ,

    CONSTRAINT fk_auth_sessions_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_session_expiry
        CHECK (expires_at > created_at)
);

CREATE INDEX IF NOT EXISTS idx_auth_sessions_user
    ON auth_sessions (user_id);

CREATE INDEX IF NOT EXISTS idx_auth_sessions_active
    ON auth_sessions (user_id, expires_at)
    WHERE revoked_at IS NULL;

-- ==============================================================
-- Ma khoi phuc (recovery codes): chi dung khi nguoi dung mat
-- thiet bi gan Google Authenticator. Moi ma dung duoc 1 lan.
-- ==============================================================
CREATE TABLE IF NOT EXISTS recovery_codes (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    -- BCrypt hash cua ma da chuan hoa (uppercase, bo dau gach)
    code_hash VARCHAR(255) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    used_at TIMESTAMPTZ,

    CONSTRAINT fk_recovery_codes_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_recovery_codes_user_unused
    ON recovery_codes (user_id)
    WHERE used_at IS NULL;


-- ==============================================================
-- Nhat ky thao tac quan tri (audit log).
--
-- Ghi lai moi thao tac thay doi trang thai nguoi dung de biet
-- ai da lam gi, vao luc nao. Chi ghi them (append-only).
-- target_user_id KHONG dat khoa ngoai de giu duoc log sau khi
-- tai khoan bi xoa han.
-- ==============================================================
CREATE TABLE IF NOT EXISTS admin_audit_log (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    admin_username VARCHAR(100) NOT NULL,

    -- USER_LOCKED, USER_UNLOCKED, SESSIONS_REVOKED,
    -- TOTP_RESET, USER_DELETED
    action VARCHAR(50) NOT NULL,

    target_user_id BIGINT,

    target_phone VARCHAR(255),

    detail VARCHAR(500),

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_admin_audit_created
    ON admin_audit_log (created_at DESC);

CREATE INDEX IF NOT EXISTS idx_admin_audit_target
    ON admin_audit_log (target_user_id);


-- ==============================================================
-- Ma khoa (passkey / WebAuthn credential), v7.
--
-- Server chi giu khoa cong khai (COSE). Khoa rieng nam tren thiet
-- bi cua nguoi dung. Moi nguoi dung co the co nhieu ma khoa.
-- ==============================================================
CREATE TABLE IF NOT EXISTS passkey_credentials (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    user_id BIGINT NOT NULL,

    -- Credential ID, base64url, duy nhat tren toan he thong
    credential_id VARCHAR(1400) NOT NULL,

    -- User handle (base64url) gui cho authenticator luc dang ky
    user_handle VARCHAR(128) NOT NULL,

    -- COSE_Key (CBOR)
    public_key_cose BYTEA NOT NULL,

    sign_count BIGINT NOT NULL DEFAULT 0,

    -- internal,hybrid,usb,... cach nhau bang dau phay
    transports VARCHAR(100),

    name VARCHAR(100) NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    last_used_at TIMESTAMPTZ,

    CONSTRAINT uq_passkey_credential_id UNIQUE (credential_id),

    CONSTRAINT fk_passkey_credentials_user
        FOREIGN KEY (user_id)
        REFERENCES users(id)
        ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_passkey_credentials_user
    ON passkey_credentials (user_id);

CREATE INDEX IF NOT EXISTS idx_passkey_credentials_handle
    ON passkey_credentials (user_handle);
