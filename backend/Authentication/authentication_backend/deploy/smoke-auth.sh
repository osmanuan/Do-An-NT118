#!/usr/bin/env bash
# ==============================================================
# StudyY Auth - kiem thu toan bo luong xac thuc bang curl
#
# Chay tren VPS (sau khi service da start):
#   bash /opt/studyy/scripts/smoke-auth.sh
#
# Tham so:
#   BASE_URL   mac dinh http://127.0.0.1:8081
#   PHONE      mac dinh 0912345678
#   PASSWORD   mac dinh MatKhau123
#
# Script tu tinh ma TOTP bang python3 (RFC 6238) de khong phu thuoc
# vao dien thoai khi kiem thu tu dong.
# ==============================================================

set -uo pipefail

BASE_URL="${BASE_URL:-http://127.0.0.1:8081}"
PHONE="${PHONE:-0912345678}"
PASSWORD="${PASSWORD:-MatKhau123}"
NEW_PASSWORD="${NEW_PASSWORD:-MatKhauMoi456}"

PASS=0
FAIL=0

green() { printf '\033[32m%s\033[0m\n' "$1"; }
red()   { printf '\033[31m%s\033[0m\n' "$1"; }

check() {
    local label="$1" expected="$2" actual="$3"
    if [ "$expected" = "$actual" ]; then
        green "PASS  $label  (HTTP $actual)"
        PASS=$((PASS + 1))
    else
        red   "FAIL  $label  (expected $expected, got $actual)"
        FAIL=$((FAIL + 1))
    fi
}

status() {
    # $1 = method, $2 = path, $3 = body (optional), $4 = token (optional)
    local method="$1" path="$2" body="${3:-}" token="${4:-}"
    local args=(-s -o /tmp/studyy-body.json -w '%{http_code}' -X "$method" "$BASE_URL$path" -H 'Content-Type: application/json')
    [ -n "$token" ] && args+=(-H "Authorization: Bearer $token")
    [ -n "$body" ] && args+=(-d "$body")
    curl "${args[@]}"
}

json_field() {
    python3 -c "import json,sys;d=json.load(open('/tmp/studyy-body.json'));print(eval('d'+sys.argv[1]))" "$1" 2>/dev/null
}

totp_now() {
    python3 - "$1" <<'PY'
import base64, hmac, hashlib, struct, sys, time
secret = sys.argv[1]
pad = '=' * ((8 - len(secret) % 8) % 8)
key = base64.b32decode(secret.upper() + pad)
counter = int(time.time()) // 30
msg = struct.pack('>Q', counter)
digest = hmac.new(key, msg, hashlib.sha1).digest()
offset = digest[-1] & 0x0F
code = struct.unpack('>I', digest[offset:offset + 4])[0] & 0x7FFFFFFF
print(str(code % 1000000).zfill(6))
PY
}

echo "=== 1. Register ==="
code=$(status POST /api/v1/auth/register "{
  \"lastName\": \"Nguyen\", \"firstName\": \"An\",
  \"phoneNumber\": \"$PHONE\",
  \"email\": \"smoke-$PHONE@example.com\",
  \"password\": \"$PASSWORD\",
  \"confirmPassword\": \"$PASSWORD\", \"acceptedTerms\": true
}")
if [ "$code" = "201" ]; then
    green "PASS  register (HTTP 201)"
    PASS=$((PASS + 1))
elif [ "$code" = "400" ] && grep -q 'đã được đăng ký' /tmp/studyy-body.json; then
    green "SKIP  register (so dien thoai da ton tai - chay lai tu truoc)"
else
    red   "FAIL  register (HTTP $code)"; cat /tmp/studyy-body.json; FAIL=$((FAIL + 1))
fi

# Lay secret: neu dang ky moi thi lay tu response, neu da ton tai thi
# phai dung /totp/setup (can mat khau).
SECRET=$(json_field "['data']['totp']['secret']" || true)

if [ -z "$SECRET" ] || [ "$SECRET" = "None" ]; then
    echo "=== 1b. Totp setup (tai khoan da ton tai) ==="
    code=$(status POST /api/v1/auth/totp/setup "{\"phoneNumber\": \"$PHONE\", \"password\": \"$PASSWORD\"}")
    if [ "$code" = "409" ]; then
        echo "TOTP da bat - bo qua setup va di tiep voi dang nhap."
        SECRET=""
    else
        check "totp/setup" 200 "$code"
        SECRET=$(json_field "['data']['secret']")
    fi
fi

if [ -n "$SECRET" ] && [ "$SECRET" != "None" ]; then
    echo "=== 2. Totp confirm (secret=${SECRET:0:6}...) ==="
    CODE=$(totp_now "$SECRET")
    code=$(status POST /api/v1/auth/totp/confirm "{\"phoneNumber\": \"$PHONE\", \"code\": \"$CODE\"}")
    check "totp/confirm" 200 "$code"
    RECOVERY=$(json_field "['data']['recoveryCodes'][0]")
    echo "     recovery code mau: $RECOVERY"
fi

echo "=== 3. Login sai mat khau ==="
code=$(status POST /api/v1/auth/login "{\"phoneNumber\": \"$PHONE\", \"password\": \"SaiMatKhau\"}")
check "login sai mat khau -> 401" 401 "$code"

echo "=== 4. Login dung ==="
code=$(status POST /api/v1/auth/login "{\"phoneNumber\": \"$PHONE\", \"password\": \"$PASSWORD\"}")
check "login" 200 "$code"
ACCESS=$(json_field "['data']['accessToken']")
REFRESH=$(json_field "['data']['refreshToken']")

echo "=== 5. GET /auth/me ==="
code=$(status GET /api/v1/auth/me "" "$ACCESS")
check "me co token" 200 "$code"
code=$(status GET /api/v1/auth/me "")
check "me khong token -> 401" 401 "$code"

echo "=== 6. Refresh rotation ==="
code=$(status POST /api/v1/auth/refresh "{\"refreshToken\": \"$REFRESH\"}")
check "refresh" 200 "$code"
NEW_REFRESH=$(json_field "['data']['refreshToken']")
NEW_ACCESS=$(json_field "['data']['accessToken']")

code=$(status POST /api/v1/auth/refresh "{\"refreshToken\": \"$REFRESH\"}")
check "refresh token cu -> 401" 401 "$code"

echo "=== 7. Forgot / reset bang TOTP ==="
code=$(status POST /api/v1/auth/password/forgot "{\"phoneNumber\": \"$PHONE\"}")
check "password/forgot" 200 "$code"

if [ -n "${SECRET:-}" ] && [ "$SECRET" != "None" ]; then
    # Doi ma moi (co the trung cua so 30s voi lan confirm -> doi 1 buoc)
    sleep 2
    CODE=$(totp_now "$SECRET")
    code=$(status POST /api/v1/auth/password/reset "{
      \"phoneNumber\": \"$PHONE\", \"code\": \"$CODE\",
      \"newPassword\": \"$NEW_PASSWORD\", \"confirmPassword\": \"$NEW_PASSWORD\"
    }")
    check "password/reset" 200 "$code"

    code=$(status POST /api/v1/auth/login "{\"phoneNumber\": \"$PHONE\", \"password\": \"$PASSWORD\"}")
    check "mat khau cu -> 401" 401 "$code"

    code=$(status POST /api/v1/auth/login "{\"phoneNumber\": \"$PHONE\", \"password\": \"$NEW_PASSWORD\"}")
    check "mat khau moi" 200 "$code"
    ACCESS=$(json_field "['data']['accessToken']")
    REFRESH=$(json_field "['data']['refreshToken']")
fi

echo "=== 8. Change password ==="
# Buoc 7 chi doi mat khau khi co SECRET. Khong co SECRET thi mat khau
# hien tai van la $PASSWORD, nen phai xac dinh dung gia tri dang dung
# thay vi luon gia dinh la $NEW_PASSWORD.
if [ -n "${SECRET:-}" ] && [ "$SECRET" != "None" ]; then
    CUR="$NEW_PASSWORD"
    TARGET="$PASSWORD"
else
    CUR="$PASSWORD"
    TARGET="$NEW_PASSWORD"
fi

code=$(status POST /api/v1/auth/password/change "{
  \"currentPassword\": \"$CUR\",
  \"newPassword\": \"$TARGET\",
  \"confirmPassword\": \"$TARGET\"
}" "$ACCESS")
check "password/change" 200 "$code"

# Doi mat khau thu hoi toan bo phien cu (dung thiet ke), nen phai
# dang nhap lai de co token cho buoc logout.
code=$(status POST /api/v1/auth/login "{\"phoneNumber\": \"$PHONE\", \"password\": \"$TARGET\"}")
check "login sau doi mat khau" 200 "$code"
ACCESS=$(json_field "['data']['accessToken']")
NEW_REFRESH=$(json_field "['data']['refreshToken']")

echo "=== 9. Logout ==="
code=$(status POST /api/v1/auth/logout "{\"refreshToken\": \"$NEW_REFRESH\"}")
check "logout" 200 "$code"
code=$(status POST /api/v1/auth/refresh "{\"refreshToken\": \"$NEW_REFRESH\"}")
check "refresh sau logout -> 401" 401 "$code"

echo
echo "=============================================="
echo " PASS: $PASS   FAIL: $FAIL"
echo "=============================================="
[ "$FAIL" -eq 0 ]