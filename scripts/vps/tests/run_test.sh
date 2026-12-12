#!/usr/bin/env bash
# Kiem tra build/launch bang Maven, Java va health check gia; khong can database.
set -euo pipefail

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
