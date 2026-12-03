#!/usr/bin/env bash
# ==============================================================
# StudyY Study - smoke test (chay TREN VPS)
#
#   bash smoke-study.sh <jwt-access-token> [user-id]
#
# Study service chi nghe 127.0.0.1:8082 nen moi request duoi day deu
# di qua loopback. Khong can mo cong ra internet.
# ==============================================================

set -uo pipefail

BASE=${BASE:-http://127.0.0.1:8082}
TOKEN="${1:-}"
USER_ID="${2:-0}"
PASS=0
FAIL=0

if [ -z "$TOKEN" ]; then
    echo "Dung: $0 <jwt-access-token> [user-id]" >&2
    exit 1
fi

AUTH="Authorization: Bearer $TOKEN"

check() {
    local name="$1" expected="$2" actual="$3"

    if [ "$expected" = "$actual" ]; then
        PASS=$((PASS + 1))
        printf '  \033[32mPASS\033[0m %-52s %s\n' "$name" "$actual"
    else
        FAIL=$((FAIL + 1))
        printf '  \033[31mFAIL\033[0m %-52s got=%s want=%s\n' "$name" "$actual" "$expected"
    fi
}

code() {
    curl -s -o /tmp/study_body.json -w '%{http_code}' "$@"
}

echo "== 1. Health =="
check "GET /api/v1/health" 200 "$(code "$BASE/api/v1/health")"

echo "== 2. Khong co token =="
check "GET /active (no auth)" 401 "$(code -H 'Authorization:' "$BASE/api/v1/study-sessions/active")"

echo "== 3. Token sai =="
check "GET /active (bad token)" 401 "$(code -H 'Authorization: Bearer abc.def.ghi' "$BASE/api/v1/study-sessions/active")"

echo "== 4. Active khi chua co phien =="
check "GET /active (empty)" 204 "$(code -H "$AUTH" "$BASE/api/v1/study-sessions/active")"

echo "== 5. Start FLASHCARD =="
check "POST /start" 200 "$(code -X POST -H "$AUTH" -H 'Content-Type: application/json' \
    -d '{"activityType":"FLASHCARD"}' "$BASE/api/v1/study-sessions/start")"

SESSION=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['sessionId'])" 2>/dev/null || echo "")
STATUS=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['status'])" 2>/dev/null || echo "")
TOTAL=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['totalActiveSeconds'])" 2>/dev/null || echo "")
SERVER_TIME=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['serverTime'])" 2>/dev/null || echo "")

check "  status STUDYING" STUDYING "$STATUS"
check "  co serverTime" true "$([ -n "$SERVER_TIME" ] && echo true || echo false)"
check "  total = 0" 0 "$TOTAL"
echo "  sessionId=$SESSION"

echo "== 6. Start lan 2 (idempotent) =="
CODE2=$(code -X POST -H "$AUTH" -H 'Content-Type: application/json' \
    -d '{"activityType":"FLASHCARD"}' "$BASE/api/v1/study-sessions/start")
SAME=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['sessionId'])" 2>/dev/null || echo "")
check "POST /start (2nd)" 200 "$CODE2"
check "  cung sessionId" "$SESSION" "$SAME"

echo "== 7. Active tra phien vua tao =="
check "GET /active" 200 "$(code -H "$AUTH" "$BASE/api/v1/study-sessions/active")"

echo "== 8. Heartbeat =="
check "POST /{id}/heartbeat" 200 "$(code -X POST -H "$AUTH" \
    "$BASE/api/v1/study-sessions/$SESSION/heartbeat")"
HB=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['lastHeartbeatAt'])" 2>/dev/null || echo "")
check "  co lastHeartbeatAt" true "$([ -n "$HB" ] && [ "$HB" != "None" ] && echo true || echo false)"

echo "== 9. Heartbeat theo phien active =="
check "POST /active/heartbeat" 200 "$(code -X POST -H "$AUTH" \
    "$BASE/api/v1/study-sessions/active/heartbeat")"

echo "== 10. End =="
sleep 2
check "POST /{id}/end" 200 "$(code -X POST -H "$AUTH" \
    "$BASE/api/v1/study-sessions/$SESSION/end")"
END_STATUS=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['status'])" 2>/dev/null || echo "")
END_REASON=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['closedReason'])" 2>/dev/null || echo "")
END_TOTAL=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['totalActiveSeconds'])" 2>/dev/null || echo "")
CUR_SEG=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['currentSegmentSeconds'])" 2>/dev/null || echo "")

check "  status COMPLETED" COMPLETED "$END_STATUS"
check "  closedReason MANUAL" MANUAL "$END_REASON"
check "  currentSegmentSeconds = 0" 0 "$CUR_SEG"
check "  total >= 2" true "$([ "${END_TOTAL:-0}" -ge 2 ] && echo true || echo false)"
echo "  totalActiveSeconds=$END_TOTAL"

echo "== 11. End lan 2 (idempotent) =="
check "POST /{id}/end (2nd)" 200 "$(code -X POST -H "$AUTH" \
    "$BASE/api/v1/study-sessions/$SESSION/end")"
TOTAL2=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['totalActiveSeconds'])" 2>/dev/null || echo "")
check "  total khong doi" "$END_TOTAL" "$TOTAL2"

echo "== 12. Active sau khi end =="
check "GET /active (after end)" 204 "$(code -H "$AUTH" "$BASE/api/v1/study-sessions/active")"

echo "== 13. Session khong ton tai =="
check "POST /999999999/end" 404 "$(code -X POST -H "$AUTH" \
    "$BASE/api/v1/study-sessions/999999999/end")"

echo "== 14. Hoc ngoai app =="
check "POST /start OUTSIDE_STUDY" 200 "$(code -X POST -H "$AUTH" -H 'Content-Type: application/json' \
    -d '{"activityType":"OUTSIDE_STUDY"}' "$BASE/api/v1/study-sessions/start")"
OUT_ID=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['sessionId'])" 2>/dev/null || echo "")
OUT_STATUS=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['status'])" 2>/dev/null || echo "")
check "  status WAITING" WAITING "$OUT_STATUS"

check "POST /{id}/face-down" 200 "$(code -X POST -H "$AUTH" \
    "$BASE/api/v1/study-sessions/$OUT_ID/face-down")"
DOWN_STATUS=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['status'])" 2>/dev/null || echo "")
check "  status STUDYING" STUDYING "$DOWN_STATUS"

sleep 2

check "POST /{id}/pick-up" 200 "$(code -X POST -H "$AUTH" \
    "$BASE/api/v1/study-sessions/$OUT_ID/pick-up")"
UP_STATUS=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['status'])" 2>/dev/null || echo "")
UP_TOTAL=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['totalActiveSeconds'])" 2>/dev/null || echo "")
check "  status PAUSED" PAUSED "$UP_STATUS"
check "  total >= 2" true "$([ "${UP_TOTAL:-0}" -ge 2 ] && echo true || echo false)"

check "POST /{id}/face-down (resume)" 200 "$(code -X POST -H "$AUTH" \
    "$BASE/api/v1/study-sessions/$OUT_ID/face-down")"
check "POST /{id}/end (outside)" 200 "$(code -X POST -H "$AUTH" \
    "$BASE/api/v1/study-sessions/$OUT_ID/end")"
OUT_END=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['status'])" 2>/dev/null || echo "")
OUT_TOTAL=$(python3 -c "import json;print(json.load(open('/tmp/study_body.json'))['data']['totalActiveSeconds'])" 2>/dev/null || echo "")
check "  status COMPLETED" COMPLETED "$OUT_END"
check "  total giu nguyen >= 2" true "$([ "${OUT_TOTAL:-0}" -ge 2 ] && echo true || echo false)"

echo "== 15. Internal end-active (secret sai) =="
check "POST /internal/end-active (bad secret)" 401 "$(code -X POST \
    -H 'X-Internal-Secret: wrong-secret' -H 'Content-Type: application/json' \
    -d "{\"userId\":$USER_ID}" "$BASE/internal/study-sessions/end-active")"

echo
echo "-------------------------------"
printf 'PASS=%d  FAIL=%d\n' "$PASS" "$FAIL"
[ "$FAIL" -eq 0 ] || exit 1
