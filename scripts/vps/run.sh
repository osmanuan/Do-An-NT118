#!/usr/bin/env bash
# Chay 6 service StudyY tu repo, tu build JAR con thieu bang Maven Wrapper.
#
#   bash run.sh auth            # chay 1 service o tien trinh hien tai (dung trong tmux)
#   bash run.sh start|stop|status   # chay ca 6 bang nohup (khong can tmux)
#   bash run.sh build [service]    # build lai 1 hoac ca 6 service, khong khoi dong
#   bash run.sh log [all|login]    # xem access log trong RAM (login: chi dang nhap)
#
# Bien tuy chon:
#   REPO=<repo>            thu muc chua backend/ (mac dinh: repo chua script nay)
#   ENVDIR=<thu muc>       thu muc chua *.env (mac dinh: scripts/vps/env)
set -euo pipefail

HERE=$(cd "$(dirname "$0")" && pwd)
REPO="${REPO:-$(cd "$HERE/../.." && pwd)}"   # mac dinh: chinh repo chua script nay
ENVDIR="${ENVDIR:-$HERE/env}"               # mac dinh: scripts/vps/env
LOGDIR="${LOGDIR:-$HERE/logs}"
RUNPID="${RUNPID:-$HERE/pids}"
ACCESSLOG_DIR="${ACCESSLOG_DIR:-/dev/shm/studyy-access}"
mkdir -p "$LOGDIR" "$RUNPID"

jar_of() {
    case "$1" in
    auth)      echo "$REPO/backend/Authentication/authentication_backend/target/demo-0.0.1-SNAPSHOT.jar" ;;
    study)     echo "$REPO/backend/Time/outside_study+summary_time/target/study_backend-0.0.1-SNAPSHOT.jar" ;;
    test)      echo "$REPO/backend/Test/test_backend/target/test_backend-0.0.1-SNAPSHOT.jar" ;;
    flashcard) echo "$REPO/backend/Flashcard/flashcard_backend/target/flashcard_backend-0.0.1-SNAPSHOT.jar" ;;
    group)     echo "$REPO/backend/Group/group_backend/target/group_backend-0.0.1-SNAPSHOT.jar" ;;
    meeting)   echo "$REPO/backend/Meeting/meeting_backend/target/meeting_backend-0.0.1-SNAPSHOT.jar" ;;
    *) return 1 ;;
    esac
}

build_one() {
    local svc=$1 jar module
    jar=$(jar_of "$svc") || { echo "service la: $ORDER" >&2; return 2; }
    module="${jar%/target/*}"
    if ! command -v java >/dev/null 2>&1 || ! command -v javac >/dev/null 2>&1; then
        echo "can JDK 21 de build; Ubuntu: apt install openjdk-21-jdk-headless" >&2
        return 1
    fi
    [ -f "$module/mvnw" ] && [ -f "$module/pom.xml" ] || {
        echo "thieu mvnw hoac pom.xml: $module" >&2
        return 1
    }
    echo "dang build $svc bang Maven Wrapper (bo qua chay test)..."
    if ! (cd "$module" && bash ./mvnw -B -ntp -DskipTests package); then
        echo "LOI build $svc; xem log Maven o tren" >&2
        return 1
    fi
    [ -s "$jar" ] || { echo "build xong nhung thieu JAR: $jar" >&2; return 1; }
    echo "da build $svc: $jar"
}

ensure_jar() {
    local svc=$1 jar
    jar=$(jar_of "$svc") || return 2
    [ -s "$jar" ] && return 0
    echo "thieu JAR $svc, tu dong build..."
    build_one "$svc"
}

port_of() {
    case "$1" in
    auth) echo 8081 ;; study) echo 8082 ;; test) echo 8083 ;;
    flashcard) echo 8084 ;; group) echo 8086 ;; meeting) echo 8085 ;;
    esac
}

# Giới hạn bộ nhớ theo đúng mức đã dùng cho các service systemd trên VPS.
# Không dùng chung Xmx384m cho cả 6 JVM: tổng heap sẽ làm VPS 3.8 GiB nhanh
# chóng cạn RAM khi codex-lb, PostgreSQL và các service khác đang chạy.
xms_of() {
    case "$1" in
    auth) echo 96m ;; study) echo 64m ;;
    test|flashcard|group|meeting) echo 48m ;;
    esac
}

xmx_of() {
    case "$1" in
    auth) echo 384m ;; study) echo 256m ;;
    test|flashcard|group|meeting) echo 192m ;;
    esac
}

metaspace_of() {
    case "$1" in
    auth) echo 192m ;; study) echo 160m ;;
    test|flashcard|group|meeting) echo 128m ;;
    esac
}

java_args_for() {
    local svc=$1
    printf '%s\n' \
        "-Xms$(xms_of "$svc")" \
        "-Xmx$(xmx_of "$svc")" \
        "-XX:MaxMetaspaceSize=$(metaspace_of "$svc")" \
        '-XX:+UseSerialGC' \
        '-XX:+ExitOnOutOfMemoryError' \
        '-Dfile.encoding=UTF-8'
}

# Thu tu: auth la cong vao, group truoc meeting (meeting goi sang group)
ORDER="auth study test flashcard group meeting"

load_env() {
    local svc=$1 env="$ENVDIR/$1.env"
    [ -f "$env" ] || { echo "thieu $env" >&2; return 1; }
    set -a; . "$env"; set +a
    # Log ghi vao home, khong ghi /opt (co the khong co quyen)
    export LOG_FILE="$LOGDIR/$svc.log"
}

run_one() {
    local svc=$1 jar
    local -a extra=() java_args=()
    jar=$(jar_of "$svc") || { echo "service la: $ORDER" >&2; exit 2; }
    [ -f "$ENVDIR/$svc.env" ] || { echo "thieu $ENVDIR/$svc.env" >&2; exit 1; }
    ensure_jar "$svc" || return 1
    load_env "$svc"
    # Module auth khong co application.properties trong git: nap tuy chinh rieng neu co.
    if [ "$svc" = auth ] && [ -f "$ENVDIR/auth.extra.properties" ]; then
        extra=(--spring.config.additional-location="file:$ENVDIR/auth.extra.properties")
    fi
    mapfile -t java_args < <(java_args_for "$svc")
    exec java "${java_args[@]}" -jar "$jar" "${extra[@]}"
}

wait_for_health() {
    local svc=$1 port=$2
    # Các service thường sẵn sàng trong khoảng 40–45 giây khi chạy tuần tự.
    # Cho phép override khi VPS chậm hơn, nhưng không chờ 90 giây mặc định cho
    # từng service như phiên bản cũ.
    local timeout_seconds="${START_TIMEOUT_SECONDS:-60}"
    local attempts=$((timeout_seconds / 2))
    local attempt

    [ "$attempts" -ge 1 ] || attempts=1
    echo "dang cho $svc khoi dong (toi da ${timeout_seconds}s)..."
    for ((attempt = 1; attempt <= attempts; attempt++)); do
        if curl --fail --silent --show-error --connect-timeout 1 --max-time 3 \
            "http://127.0.0.1:$port/api/v1/health" >/dev/null 2>&1; then
            echo "OK      $svc :$port"
            return 0
        fi
        sleep 2
    done

    echo "LOI     $svc :$port — xem $LOGDIR/$svc.out" >&2
    return 1
}

# Xem access log Tomcat (nam trong RAM, khong ghi ra dia).
# $1 = all (moi request) | login (chi dang nhap/dang ky/doi mat khau)
tail_logs() {
    local mode=${1:-all} dir="$ACCESSLOG_DIR" waited=0 limit="${ACCESSLOG_WAIT:-60}"
    case "$mode" in
    all|login) ;;
    *)
        echo "che do log la: all | login" >&2
        return 2
        ;;
    esac

    # Cho toi khi co request dau tien (mac dinh 60 giay)
    while [ ! -e "$dir"/access*.log ] && [ "$waited" -lt "$limit" ]; do
        sleep 1
        waited=$((waited + 1))
    done
    if ! ls "$dir"/access*.log >/dev/null 2>&1; then
        echo "chua co access log trong $dir; mo https://studxy-api.finnvnoi.top de tao request" >&2
        return 1
    fi

    if [ "$mode" = login ]; then
        exec tail -F "$dir"/access*.log 2>/dev/null |
            grep --line-buffered -E '/auth/|/login|/register|password|/users'
    fi
    exec tail -F "$dir"/access*.log
}

case "${1:-}" in
build)
    if [ -n "${2:-}" ]; then
        build_one "$2"
    else
        for svc in $ORDER; do
            build_one "$svc" || exit 1
        done
    fi
    ;;
log)
    tail_logs "${2:-all}"
    ;;
auth|study|test|flashcard|group|meeting)
    run_one "$1"
    ;;
start)
    # Build truoc khi launch de khong vua chay Maven vua khoi dong cac JVM.
    for svc in $ORDER; do
        [ -f "$ENVDIR/$svc.env" ] || { echo "thieu $ENVDIR/$svc.env" >&2; exit 1; }
        ensure_jar "$svc" || exit 1
    done
    for svc in $ORDER; do
        port=$(port_of "$svc")
        jar=$(jar_of "$svc")

        # Không tạo thêm JVM nếu service này đã sẵn sàng. Điều này làm cho
        # `start` an toàn khi chạy lại sau SSH disconnect hoặc deploy lỗi.
        if curl --fail --silent --connect-timeout 1 --max-time 3 \
            "http://127.0.0.1:$port/api/v1/health" >/dev/null 2>&1; then
            echo "da san sang $svc :$port"
            continue
        fi

        (
            set -a; . "$ENVDIR/$svc.env"; set +a
            export LOG_FILE="$LOGDIR/$svc.log"
            extra=()
            [ "$svc" = auth ] && [ -f "$ENVDIR/auth.extra.properties" ] &&
                extra=(--spring.config.additional-location="file:$ENVDIR/auth.extra.properties")
            mapfile -t java_args < <(java_args_for "$svc")
            nohup java "${java_args[@]}" \
                -jar "$jar" "${extra[@]}" >> "$LOGDIR/$svc.out" 2>&1 &
            echo $! > "$RUNPID/$svc.pid"
        )
        echo "da chay $svc :$port pid $(cat "$RUNPID/$svc.pid")"
        wait_for_health "$svc" "$port" || exit 1
    done
    ;;
stop)
    for svc in $ORDER; do
        if [ -f "$RUNPID/$svc.pid" ]; then
            kill "$(cat "$RUNPID/$svc.pid")" 2>/dev/null || true
            rm -f "$RUNPID/$svc.pid"
            echo "da dung $svc"
        fi
    done
    ;;
status)
    for svc in $ORDER; do
        port=$(port_of "$svc")
        printf '%-10s :%s  ' "$svc" "$port"
        curl -s -o /dev/null -w '%{http_code}\n' "http://127.0.0.1:$port/api/v1/health" || echo down
    done
    ;;
*)
    echo "Dung:"
    echo "  bash run.sh <auth|study|test|flashcard|group|meeting>   # chay 1 service (tmux)"
    echo "  bash run.sh start|stop|status                            # chay ca 6 (nohup)"
    echo "  bash run.sh build [service]                             # build lai, khong chay"
    echo "  bash run.sh log [all|login]                             # xem access log"
    exit 2
    ;;
esac
