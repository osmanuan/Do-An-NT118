#!/usr/bin/env bash
# ==============================================================
# StudyY Study - provisioning mot lan tren VPS
#
# Chay bang root:  bash remote-setup.sh <internal-secret>
#
# Script nay IDEMPOTENT. No KHONG dong vao service khac dang chay.
# Chi them:
#   - /opt/studyy-study/{app,config,logs}
#   - schema "study" trong DB studyy_dtb (dung chung voi auth)
#   - /opt/studyy-study/.env (chmod 600)
#   - systemd unit studyy-study
#
# LUU Y: study service chi nghe 127.0.0.1:8082, KHONG mo ra internet.
# Diem vao HTTPS duy nhat van la auth service (:8081).
# ==============================================================

set -euo pipefail

APP_DIR=/opt/studyy-study
AUTH_APP_DIR=/opt/studyy
DB_NAME=${DB_NAME:-studyy_dtb}
DB_USER=${DB_USER:-studyy_app}
SCHEMA_SRC=${SCHEMA_SRC:-$APP_DIR/db/scheme.sql}
INTERNAL_SECRET="${1:-}"

log() { printf '\n\033[36m==> %s\033[0m\n' "$1"; }

if [ "$(id -u)" -ne 0 ]; then
    echo "Phai chay bang root" >&2
    exit 1
fi

log "1. Kiem tra user he thong studyy"
if ! id studyy >/dev/null 2>&1; then
    useradd --system --no-create-home --shell /usr/sbin/nologin studyy
    echo "da tao user studyy"
else
    echo "user studyy da ton tai"
fi

log "2. Tao cay thu muc $APP_DIR"
mkdir -p "$APP_DIR"/{app,config,db,logs}
chown -R studyy:studyy "$APP_DIR"
chmod 750 "$APP_DIR"
chmod 755 "$APP_DIR/app"
chmod 750 "$APP_DIR/logs" "$APP_DIR/config"
echo "ok"

log "3. Doc secret tu auth neu khong truyen tham so"
ENV_FILE="$APP_DIR/.env"
AUTH_ENV="$AUTH_APP_DIR/.env"

if [ -z "$INTERNAL_SECRET" ]; then
    if grep -qs '^STUDYY_INTERNAL_SECRET=' "$AUTH_ENV"; then
        INTERNAL_SECRET=$(grep '^STUDYY_INTERNAL_SECRET=' "$AUTH_ENV" | cut -d= -f2-)
        echo "lay STUDYY_INTERNAL_SECRET tu $AUTH_ENV"
    else
        INTERNAL_SECRET=$(openssl rand -hex 32)
        echo "sinh secret moi"
    fi
fi

# JWT secret PHAI trung voi auth, neu khong study khong verify duoc token
if grep -qs '^JWT_SECRET_BASE64=' "$AUTH_ENV"; then
    JWT_SECRET=$(grep '^JWT_SECRET_BASE64=' "$AUTH_ENV" | cut -d= -f2-)
else
    echo "KHONG tim thay JWT_SECRET_BASE64 trong $AUTH_ENV" >&2
    exit 1
fi

if grep -qs '^DB_PASSWORD=' "$AUTH_ENV"; then
    DB_PASS=$(grep '^DB_PASSWORD=' "$AUTH_ENV" | cut -d= -f2-)
else
    echo "KHONG tim thay DB_PASSWORD trong $AUTH_ENV" >&2
    exit 1
fi

if [ ! -f "$ENV_FILE" ]; then
    cat > "$ENV_FILE" <<EOF
# StudyY Study - bien moi truong cho systemd (EnvironmentFile)
# KHONG commit file nay. Chmod 600.
SPRING_PROFILES_ACTIVE=prod
SERVER_PORT=8082
DB_URL=jdbc:postgresql://127.0.0.1:5432/${DB_NAME}
DB_USERNAME=${DB_USER}
DB_PASSWORD=${DB_PASS}
JWT_SECRET_BASE64=${JWT_SECRET}
AUTH_BASE_URL=http://127.0.0.1:8081
STUDYY_INTERNAL_SECRET=${INTERNAL_SECRET}
LOG_FILE=${APP_DIR}/logs/study.log

# Chong phong gio khi app bi kill / mat mang
STUDY_HEARTBEAT_TIMEOUT_SECONDS=120
STUDY_HEARTBEAT_GRACE_SECONDS=60
STUDY_MAX_SEGMENT_SECONDS=43200
STUDY_REAP_INTERVAL_MS=60000

AUTH_CONNECT_TIMEOUT_MS=2000
AUTH_READ_TIMEOUT_MS=3000
EOF
    chmod 600 "$ENV_FILE"
    chown root:root "$ENV_FILE"
    echo "da tao $ENV_FILE (chmod 600)"
else
    echo "$ENV_FILE da ton tai"

    # Dong bo secret neu lech (vd auth da doi secret truoc do)
    if ! grep -qs "^STUDYY_INTERNAL_SECRET=${INTERNAL_SECRET}\$" "$ENV_FILE"; then
        sed -i "s|^STUDYY_INTERNAL_SECRET=.*|STUDYY_INTERNAL_SECRET=${INTERNAL_SECRET}|" "$ENV_FILE"
        echo "da cap nhat STUDYY_INTERNAL_SECRET"
    fi

    if ! grep -qs "^JWT_SECRET_BASE64=${JWT_SECRET}\$" "$ENV_FILE"; then
        sed -i "s|^JWT_SECRET_BASE64=.*|JWT_SECRET_BASE64=${JWT_SECRET}|" "$ENV_FILE"
        echo "da cap nhat JWT_SECRET_BASE64"
    fi
fi

log "4. Dam bao auth service biet secret + base-url cua study"
if [ -f "$AUTH_ENV" ]; then
    if grep -qs '^STUDYY_INTERNAL_SECRET=' "$AUTH_ENV"; then
        sed -i "s|^STUDYY_INTERNAL_SECRET=.*|STUDYY_INTERNAL_SECRET=${INTERNAL_SECRET}|" "$AUTH_ENV"
    else
        printf '\n# Tich hop Study Service\nSTUDYY_INTERNAL_SECRET=%s\nSTUDY_BASE_URL=http://127.0.0.1:8082\n' \
            "$INTERNAL_SECRET" >> "$AUTH_ENV"
    fi
    echo "da dong bo secret sang $AUTH_ENV"
fi

log "5. Import schema study"
if [ -f "$SCHEMA_SRC" ]; then
    su - postgres -c "psql -d ${DB_NAME} -v ON_ERROR_STOP=1 -q -f ${SCHEMA_SRC}"
    echo "da import $SCHEMA_SRC"
else
    echo "KHONG tim thay $SCHEMA_SRC - upload roi chay lai" >&2
fi

log "6. Cai systemd unit"
install -o root -g root -m 644 "$APP_DIR/scripts/studyy-study.service" \
    /etc/systemd/system/studyy-study.service
systemctl daemon-reload
systemctl enable studyy-study >/dev/null
echo "ok"

log "7. Kiem tra"
su - postgres -c "psql -d ${DB_NAME} -Atc \"select table_schema||'.'||table_name from information_schema.tables where table_schema='study' order by 1\"" || true
echo
echo "  APP_DIR  : $APP_DIR"
echo "  ENV_FILE : $ENV_FILE"
echo "  Listen   : 127.0.0.1:8082 (loopback only)"
echo
echo "Buoc tiep: bash $APP_DIR/scripts/deploy.sh /root/study_backend.jar"
