#!/usr/bin/env bash
# Kiem tra build/launch (Maven, Java, health gia) va logic setup (env, secret, LiveKit); khong can database.
set -euo pipefail

# Test build/launch khong duoc cham apt, PostgreSQL hay LiveKit that.
export STUDYY_SKIP_SETUP=1 SKIP_LIVEKIT=1

RUN=$(cd "$(dirname "$0")/.." && pwd)/run.sh
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
mkdir -p "$WORK/bin"
export PATH="$WORK/bin:$PATH"

cat > "$WORK/bin/java" <<'EOF'
#!/usr/bin/env bash
printf 'java\n' >> "$TRACE"
EOF
cat > "$WORK/bin/javac" <<'EOF'
#!/usr/bin/env bash
exit 0
EOF
cat > "$WORK/bin/curl" <<'EOF'
#!/usr/bin/env bash
printf 'health\n' >> "$TRACE"
exit 0
EOF
chmod +x "$WORK/bin/"*

modules=(Authentication/authentication_backend 'Time/outside_study+summary_time'
    Test/test_backend Flashcard/flashcard_backend Group/group_backend Meeting/meeting_backend)
artifacts=(demo study_backend test_backend flashcard_backend group_backend meeting_backend)
services=(auth study test flashcard group meeting)

fixture() {
    local name=$1 i module
    export REPO="$WORK/$name/repo with spaces"
    export ENVDIR="$WORK/$name/env" LOGDIR="$WORK/$name/logs" RUNPID="$WORK/$name/pids"
    export TRACE="$WORK/$name/trace"
    mkdir -p "$ENVDIR"
    : > "$TRACE"
    for i in "${!modules[@]}"; do
        module="$REPO/backend/${modules[$i]}"
        mkdir -p "$module"
        : > "$module/pom.xml"
        : > "$ENVDIR/${services[$i]}.env"
        printf '%s\n' "${artifacts[$i]}-0.0.1-SNAPSHOT.jar" > "$module/.artifact"
        cat > "$module/mvnw" <<'EOF'
#!/usr/bin/env bash
set -eu
printf 'build %s %s\n' "$(basename "$PWD")" "$*" >> "$TRACE"
[ ! -e fail-build ] || exit 7
if [ ! -e omit-artifact ]; then
    mkdir -p target
    printf 'fixture jar\n' > "target/$(cat .artifact)"
fi
EOF
        # Wrapper intentionally has no executable bit: run.sh must invoke bash.
        chmod 644 "$module/mvnw"
    done
    AUTH="$REPO/backend/${modules[0]}"
}

reject() {
    if bash "$RUN" "$@" > "$WORK/rejected.out" 2>&1; then
        echo "FAIL: expected nonzero exit: $*" >&2
        exit 1
    fi
    if grep -qE '^(java|health)$' "$TRACE"; then
        echo 'FAIL: startup continued after failed preflight' >&2
        exit 1
    fi
}

fixture missing
bash "$RUN" auth > "$WORK/missing.out" 2>&1
test -s "$AUTH/target/demo-0.0.1-SNAPSHOT.jar"
grep -q 'build authentication_backend -B -ntp -DskipTests package' "$TRACE"
test "$(tail -n 1 "$TRACE")" = java
echo 'PASS: missing JAR auto-builds before foreground launch (paths with spaces)'

: > "$TRACE"
bash "$RUN" auth > "$WORK/existing.out" 2>&1
test "$(cat "$TRACE")" = java
echo 'PASS: existing JAR skips Maven'

: > "$TRACE"
bash "$RUN" build auth > "$WORK/targeted.out" 2>&1
test "$(grep -c '^build ' "$TRACE")" = 1
! grep -q '^java$' "$TRACE"
echo 'PASS: explicit build rebuilds only the selected module without launching'

fixture all
bash "$RUN" build > "$WORK/all.out" 2>&1
test "$(grep -c '^build ' "$TRACE")" = 6
! grep -q '^java$' "$TRACE"
echo 'PASS: build command packages all six modules'

fixture startup
bash "$RUN" start > "$WORK/startup.out" 2>&1
test "$(grep -c '^build ' "$TRACE")" = 6
test "$(sed -n '6p' "$TRACE" | cut -d ' ' -f 1)" = build
test "$(sed -n '7p' "$TRACE")" = health
echo 'PASS: start finishes artifact preflight before health checks or launch'

fixture failed
touch "$REPO/backend/${modules[1]}/fail-build"
reject start
test "$(grep -c '^build ' "$TRACE")" = 2
echo 'PASS: Maven failure stops start before launching any JVM'

fixture noartifact
touch "$AUTH/omit-artifact"
reject auth
echo 'PASS: Maven success without expected JAR does not launch'

fixture nowrapper
rm "$AUTH/mvnw"
reject auth
test ! -s "$TRACE"
echo 'PASS: missing wrapper produces failure without launch'

fixture invalid
reject build unknown
test ! -s "$TRACE"
echo 'PASS: unknown service is rejected before Maven'

fixture logs
mkdir -p "$WORK/logbin"
cat > "$WORK/logbin/tail" <<'EOF'
#!/usr/bin/env bash
# Gia lap tail -F: in noi dung file roi thoat, de test khong bi treo.
for f in "$@"; do
    case "$f" in -*) continue ;; esac
    [ -f "$f" ] && cat "$f"
done
EOF
chmod +x "$WORK/logbin/tail"
export ACCESSLOG_DIR="$WORK/logs/accessdir"
mkdir -p "$ACCESSLOG_DIR"
printf '%s\n' '1 /api/v1/auth/login' '2 /api/v1/study-sessions' > "$ACCESSLOG_DIR/access2026.log"
PATH="$WORK/logbin:$PATH" bash "$RUN" log > "$WORK/logall.out" 2>&1
grep -q '/api/v1/auth/login' "$WORK/logall.out"
grep -q '/api/v1/study-sessions' "$WORK/logall.out"
echo 'PASS: log streams every request'

PATH="$WORK/logbin:$PATH" bash "$RUN" log login > "$WORK/loglogin.out" 2>&1
grep -q '/api/v1/auth/login' "$WORK/loglogin.out"
! grep -q '/api/v1/study-sessions' "$WORK/loglogin.out"
echo 'PASS: log login keeps only auth-related lines'

ACCESSLOG_WAIT=0 ACCESSLOG_DIR="$WORK/logs/empty" bash "$RUN" log > "$WORK/logempty.out" 2>&1 && exit 1
grep -q 'chua co access log' "$WORK/logempty.out"
echo 'PASS: log reports a missing access log without hanging'

ACCESSLOG_DIR="$ACCESSLOG_DIR" bash "$RUN" log unknown > "$WORK/logbad.out" 2>&1 && exit 1
grep -q 'che do log la' "$WORK/logbad.out"
echo 'PASS: log rejects an unknown mode'

# ---------------------------------------------------------------------------
# setup: sinh env, dong bo secret, doc livekit.yaml, nhan ra JAR cu.
# Chi dung cac ham thuan cua run.sh (khong apt, khong DB, khong mang).
# ---------------------------------------------------------------------------
unit() { # chay lenh trong shell moi da source run.sh (khong chay lenh nao cua run.sh)
    RUN_SH_SOURCE_ONLY=1 REPO="$WORK/u/repo" ENVDIR="$WORK/u/env" LOGDIR="$WORK/u/logs" RUNPID="$WORK/u/pids" \
        bash -c 'source "$1"; shift; eval "$*"' _ "$RUN" "$@"
}
mkdir -p "$WORK/u/repo" "$WORK/u/env" "$WORK/u/logs" "$WORK/u/pids"
E="$WORK/u/env"

# 1. tao du 6 env voi cac khoa bat buoc, chmod 600
unit 'MODE=setup; for s in $ORDER; do ensure_env_file $s; done' > "$WORK/gen.out" 2>&1
for s in auth study test flashcard group meeting; do
    test -s "$E/$s.env"
    test "$(stat -c %a "$E/$s.env")" = 600
    grep -q '^SPRING_PROFILES_ACTIVE=prod$' "$E/$s.env"
    grep -q '^JWT_SECRET_BASE64=.' "$E/$s.env"
done
for s in auth study test flashcard group; do
    grep -q '^DB_PASSWORD=.' "$E/$s.env"
    grep -q '^DB_URL=jdbc:postgresql://127.0.0.1:5432/studyy_dtb$' "$E/$s.env"
done
! grep -q '^DB_PASSWORD' "$E/meeting.env"
grep -q '^ADMIN_PASSWORD=.' "$E/auth.env"
grep -q '^LIVEKIT_API_URL=http://127.0.0.1:7880$' "$E/meeting.env"
echo 'PASS: setup tao du 6 tep env voi cac khoa bat buoc (chmod 600)'

# 2. secret dung chung giong nhau
test "$(grep -h '^JWT_SECRET_BASE64=' "$E"/*.env | sort -u | wc -l)" = 1
test "$(grep -h '^DB_PASSWORD=' "$E"/*.env | sort -u | wc -l)" = 1
test "$(grep -h '^STUDYY_INTERNAL_SECRET=' "$E/auth.env" "$E/study.env" | sort -u | wc -l)" = 1
test "$(grep -h '^INTERNAL_SECRET=' "$E/group.env" "$E/meeting.env" | sort -u | wc -l)" = 1
echo 'PASS: JWT, mat khau DB va secret noi bo giong nhau giua cac service'

# 3. chay lai khong doi gi (idempotent)
before=$(sha256sum "$E"/*.env | sha256sum)
unit 'MODE=setup; for s in $ORDER; do ensure_env_file $s; done' > "$WORK/gen2.out" 2>&1
test "$(sha256sum "$E"/*.env | sha256sum)" = "$before"
! grep -q 'DA SUA' "$WORK/gen2.out"
echo 'PASS: chay lai khong ghi de secret da co'

# 4. secret lech duoc dong bo theo auth; khoa tuy chinh khac duoc giu
sed -i 's/^JWT_SECRET_BASE64=.*/JWT_SECRET_BASE64=lech/' "$E/flashcard.env"
printf 'CUSTOM_KEEP=giu-lai\n' >> "$E/flashcard.env"
unit 'MODE=setup; sync_secret JWT_SECRET_BASE64 auth study test flashcard group meeting' > "$WORK/sync.out" 2>&1
test "$(grep -h '^JWT_SECRET_BASE64=' "$E"/*.env | sort -u | wc -l)" = 1
grep -q '^CUSTOM_KEEP=giu-lai$' "$E/flashcard.env"
grep -q 'dong bo JWT_SECRET_BASE64' "$WORK/sync.out"
echo 'PASS: secret lech duoc dong bo, khoa tuy chinh khac duoc giu'

# 5. check bao thieu, khong sua tep nao
cp "$E/test.env" "$WORK/test.env.bak"
sed -i '/^DB_PASSWORD=/d' "$E/test.env"
sum_before=$(sha256sum "$E"/*.env | sha256sum)
if unit 'MODE=check; ensure_env_file test; [ "$PROBLEMS" -eq 0 ]' > "$WORK/chk.out" 2>&1; then
    echo 'FAIL: check phai bao thieu DB_PASSWORD' >&2
    exit 1
fi
grep -q 'test.env thieu DB_PASSWORD' "$WORK/chk.out"
test "$(sha256sum "$E"/*.env | sha256sum)" = "$sum_before"
cp "$WORK/test.env.bak" "$E/test.env"
echo 'PASS: check bao thieu ma khong sua tep nao'

# 6. env co san duoc giu, chi bo sung khoa thieu
printf 'SERVER_PORT=9999\nJWT_SECRET_BASE64=cu\n' > "$E/study.env"
unit 'MODE=setup; ensure_env_file study' > "$WORK/keep.out" 2>&1
grep -q '^SERVER_PORT=9999$' "$E/study.env"
grep -q '^JWT_SECRET_BASE64=cu$' "$E/study.env"
grep -q '^STUDYY_INTERNAL_SECRET=.' "$E/study.env"
grep -q '^DB_PASSWORD=.' "$E/study.env"
echo 'PASS: env co san duoc giu, chi bo sung khoa thieu'

# 7. GOOGLE / PASSKEY chi ghi khi nguoi dung dat bien luc tao env
rm "$E/auth.env"
GOOGLE_WEB_CLIENT_ID=abc.apps PASSKEY_RP_ID=ex.com unit 'MODE=setup; ensure_env_file auth' > /dev/null 2>&1
grep -q '^GOOGLE_WEB_CLIENT_ID=abc.apps$' "$E/auth.env"
grep -q '^PASSKEY_RP_ID=ex.com$' "$E/auth.env"
echo 'PASS: tuy chon Google/passkey duoc ghi khi tao env'

# 8. livekit.yaml: lay cap key/secret dau tien, bo qua binh luan
printf '%s\n' 'port: 7880' 'keys:' '  # chu thich' '  APIabc: sec123' '  APIdef: sec456' 'logging:' '  level: info' > "$WORK/lk.yaml"
got=$(RUN_SH_SOURCE_ONLY=1 bash -c 'source "$1"; lk_conf_first_key < "$2"' _ "$RUN" "$WORK/lk.yaml" | tr '\t' ' ')
test "$got" = 'APIabc sec123'
echo 'PASS: doc dung cap key/secret dau tien trong livekit.yaml'

# 9. JDBC URL -> host, cong, ten database
got=$(RUN_SH_SOURCE_ONLY=1 bash -c 'source "$1"; parse_jdbc "jdbc:postgresql://db.local:6543/mydb?ssl=true"; echo "$DB_HOST $DB_PORT $DB_NAME"' _ "$RUN")
test "$got" = 'db.local 6543 mydb'
echo 'PASS: tach DB_URL thanh host, cong, ten database'

# 10. JAR do run.sh build bi coi la cu khi ma nguon doi; JAR build tay duoc giu nguyen
fixture stale
bash "$RUN" build auth > /dev/null 2>&1
jar=$(ls "$AUTH"/target/*.jar)
test -f "$AUTH/target/.run-sh-src.sha256"
is_stale() { RUN_SH_SOURCE_ONLY=1 bash -c 'source "$1"; jar_stale "$2"' _ "$RUN" "$jar"; }
! is_stale
mkdir -p "$AUTH/src"
echo changed > "$AUTH/src/A.java"
is_stale
rm "$AUTH/target/.run-sh-src.sha256"
! is_stale
echo 'PASS: JAR do run.sh build duoc nhan ra la cu khi ma nguon doi; JAR build tay duoc giu'
