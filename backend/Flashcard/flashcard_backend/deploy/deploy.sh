#!/usr/bin/env bash
# ==============================================================
# StudyY Flashcard - deploy / nang cap / rollback
#
# Chay tren VPS bang root:
#   bash /opt/studyy-flashcard/scripts/deploy.sh /root/flashcard_backend.jar
#
# Script se:
#   1. backup jar hien tai
#   2. cai jar moi (giu 3 ban gan nhat)
#   3. restart systemd unit
#   4. doi health check toi da 90s
#   5. tu rollback neu that bai
# ==============================================================

set -euo pipefail

NEW_JAR="${1:-}"
APP_DIR=/opt/studyy-flashcard
UNIT=studyy-flashcard
HEALTH_URL=http://127.0.0.1:8084/api/v1/health
KEEP_RELEASES=3

if [ "$(id -u)" -ne 0 ]; then
    echo "Phai chay bang root" >&2
    exit 1
fi

if [ -z "$NEW_JAR" ] || [ ! -f "$NEW_JAR" ]; then
    echo "Dung: $0 <duong-dan-jar>" >&2
    exit 1
fi

VERSION="0.0.1-$(date +%Y%m%d-%H%M%S)"
TARGET="$APP_DIR/app/studyy-flashcard-$VERSION.jar"

log() { printf '\n\033[36m==> %s\033[0m\n' "$1"; }

log "1. Sao luu ban dang chay"
if [ -L "$APP_DIR/app/current.jar" ]; then
    PREV=$(readlink -f "$APP_DIR/app/current.jar")
    echo "ban hien tai: $PREV"
fi

log "2. Cai jar moi -> $TARGET"
install -o studyy -g studyy -m 640 "$NEW_JAR" "$TARGET"
ln -sfn "$TARGET" "$APP_DIR/app/current.jar.new"
mv -Tf "$APP_DIR/app/current.jar.new" "$APP_DIR/app/current.jar"
echo "symlink current.jar -> $TARGET"

log "3. Don ban cu (giu $KEEP_RELEASES ban)"
ls -1t "$APP_DIR"/app/studyy-flashcard-*.jar 2>/dev/null \
    | tail -n +$((KEEP_RELEASES + 1)) \
    | xargs -r rm -f

log "4. Restart service"
systemctl restart "$UNIT"

log "5. Health check (toi da 90s)"
HEALTHY=0
for i in $(seq 1 30); do
    CODE=$(curl -s -o /dev/null -w '%{http_code}' "$HEALTH_URL" || true)

    # 200 = app song va da ket noi duoc DB
    if [ "$CODE" = "200" ]; then
        HEALTHY=1
        echo "OK sau ${i}x3s (HTTP $CODE)"
        break
    fi
    sleep 3
done

if [ "$HEALTHY" -ne 1 ]; then
    echo "Health check THAT BAI - rollback" >&2
    journalctl -u "$UNIT" -n 40 --no-pager >&2 || true

    if [ -n "${PREV:-}" ] && [ -f "$PREV" ]; then
        ln -sfn "$PREV" "$APP_DIR/app/current.jar"
        systemctl restart "$UNIT"
        echo "da rollback ve $PREV" >&2
    fi
    exit 1
fi

log "6. Trang thai"
systemctl --no-pager --full status "$UNIT" | head -15 || true
echo
echo "Xong. Log: journalctl -u $UNIT -f"
