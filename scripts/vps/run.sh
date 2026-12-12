#!/usr/bin/env bash
# Chay 6 service StudyY (+ LiveKit) tu repo. Tu kiem tra va tu sua moi truong.
#
#   bash run.sh setup               # cai dat / sua moi truong cho den khi chay duoc (idempotent)
#   bash run.sh check               # chi kiem tra, KHONG sua gi; thoat khac 0 neu con thieu
#   bash run.sh start|stop|status   # setup roi chay ca 6 bang nohup (khong can tmux)
#   bash run.sh auth                # setup roi chay 1 service o tien trinh hien tai (dung trong tmux)
#   bash run.sh build [service]     # build lai 1 hoac ca 6 service, khong khoi dong
#   bash run.sh log [all|login]     # xem access log trong RAM (login: chi dang nhap)
#
# "setup" dam bao (chi lam phan con thieu, chay lai khong doi gi):
#   JDK 21 + cong cu (apt) | PostgreSQL, role, database, bang | 6 tep *.env + auth.extra.properties
#   (tu sinh secret, dong bo secret dung chung) | LiveKit (binary, livekit.yaml, service) | JAR con thieu/cu.
# Chua lam: tunnel / HTTPS / domain.
#
# Bien tuy chon:
#   REPO=<repo>             thu muc chua backend/ (mac dinh: repo chua script nay)
#   ENVDIR=<thu muc>        thu muc chua *.env (mac dinh: scripts/vps/env)
#   STUDYY_SKIP_SETUP=1     bo qua setup khi start / chay 1 service (van build JAR thieu)
#   DB_HOST DB_PORT DB_NAME DB_USER   gia tri mac dinh khi TAO env moi (127.0.0.1 5432 studyy_dtb studyy_app)
#   LIVEKIT_PUBLIC_URL      URL LiveKit app Android se dung, vd wss://lk.example.com (mac dinh ws://<ip>:7880)
#   LIVEKIT_VERSION         phien ban LiveKit khi phai tai (mac dinh 1.13.11)
#   SKIP_LIVEKIT=1          khong cai/kiem tra LiveKit
#   OPEN_FIREWALL=0         khong tu mo cong LiveKit tren ufw
#   GOOGLE_WEB_CLIENT_ID PASSKEY_RP_ID PASSKEY_ORIGINS   ghi vao auth.env khi TAO moi
set -euo pipefail

HERE=$(cd "$(dirname "$0")" && pwd)
REPO="${REPO:-$(cd "$HERE/../.." && pwd)}"   # mac dinh: chinh repo chua script nay
ENVDIR="${ENVDIR:-$HERE/env}"               # mac dinh: scripts/vps/env
LOGDIR="${LOGDIR:-$HERE/logs}"
RUNPID="${RUNPID:-$HERE/pids}"
ACCESSLOG_DIR="${ACCESSLOG_DIR:-/dev/shm/studyy-access}"
CMD="${1:-}"

DB_HOST="${DB_HOST:-127.0.0.1}"
DB_PORT="${DB_PORT:-5432}"
DB_NAME="${DB_NAME:-studyy_dtb}"
DB_USER="${DB_USER:-studyy_app}"
DB_PASS=""
LIVEKIT_VERSION="${LIVEKIT_VERSION:-1.13.11}"
LIVEKIT_BIN="${LIVEKIT_BIN:-/usr/local/bin/livekit-server}"
LIVEKIT_CONF="${LIVEKIT_CONF:-/etc/livekit/livekit.yaml}"

[ "$CMD" = check ] || mkdir -p "$LOGDIR" "$RUNPID"

# Thu tu: auth la cong vao, group truoc meeting (meeting goi sang group)
ORDER="auth study test flashcard group meeting"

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

# ==================================================================
# Ket qua cua setup / check
# ==================================================================

MODE=setup        # setup: sua; check: chi bao
VERBOSE=0         # 1: in ca dong OK
PROBLEMS=0 WARNINGS=0 CHANGES=0

say()  { [ "$VERBOSE" = 1 ] && printf 'OK       %s\n' "$*" || true; }
note() { printf 'DA SUA   %s\n' "$*"; CHANGES=$((CHANGES + 1)); }
warn() { printf 'CANH BAO %s\n' "$*" >&2; WARNINGS=$((WARNINGS + 1)); }
bad()  { printf 'THIEU    %s\n' "$*" >&2; PROBLEMS=$((PROBLEMS + 1)); }
die()  { printf 'LOI      %s\n' "$*" >&2; exit 1; }
can_fix() { [ "$MODE" = setup ]; }

# Chay lenh voi quyen root: la root thi chay thang, co sudo khong hoi mat khau thi dung sudo.
as_root() {
    if [ "$(id -u)" = 0 ]; then
        "$@"
    elif command -v sudo >/dev/null 2>&1 && sudo -n true 2>/dev/null; then
        sudo -n "$@"
    else
        echo "can quyen root de chay: $*   (chay lai bang root hoac: sudo bash $0 ${CMD:-setup})" >&2
        return 1
    fi
}

# Lenh psql voi quyen superuser postgres qua unix socket (khong can mat khau).
pg_admin() {
    if [ "$(id -u)" = 0 ]; then
        if command -v runuser >/dev/null 2>&1; then
            (cd / && runuser -u postgres -- "$@")
        else
            (cd / && su -s /bin/sh postgres -c "$(printf '%q ' "$@")")
        fi
    elif command -v sudo >/dev/null 2>&1 && sudo -n true 2>/dev/null; then
        (cd / && sudo -n -u postgres "$@")
    else
        return 1
    fi
}

in_svcs() { case " $SVCS " in *" $1 "*) return 0 ;; esac; return 1; }
is_local_host() { case "$1" in 127.0.0.1|localhost|::1|"") return 0 ;; esac; return 1; }

# ==================================================================
# Doc / ghi *.env
# ==================================================================

env_get() { # $1=tep $2=KEY  (rong neu khong co)
    [ -f "$1" ] || return 0
    local line
    line=$(grep -m1 "^$2=" "$1" 2>/dev/null || true)
    printf '%s' "${line#*=}"
}

env_set() { # $1=tep $2=KEY $3=gia-tri : ghi de hoac them dong KEY=gia-tri, giu chmod 600
    local tmp
    tmp=$(mktemp "$1.XXXXXX")
    { grep -v "^$2=" "$1" || true; } > "$tmp"
    printf '%s=%s\n' "$2" "$3" >> "$tmp"
    chmod 600 "$tmp"
    mv "$tmp" "$1"
}

first_env_value() { # $1=KEY $2...=cac service de tim, tra ve gia tri khong rong dau tien
    local key=$1 svc v
    shift
    for svc in "$@"; do
        v=$(env_get "$ENVDIR/$svc.env" "$key")
        if [ -n "$v" ]; then printf '%s' "$v"; return 0; fi
    done
    return 0
}

rand_hex()    { openssl rand -hex "$1"; }
rand_base64() { openssl rand -base64 "$1" | tr -d '\n'; }

# Gia tri sinh tu dong. Secret dung chung duoc lay tu tep da co truoc, chi sinh moi khi chua ai co.
resolve_value() {
    local v
    case "$1" in
    @jwt)    v=$(first_env_value JWT_SECRET_BASE64 auth study test flashcard group meeting)
             [ -n "$v" ] || v=$(rand_base64 48) ;;
    @dbpass) v=$(first_env_value DB_PASSWORD auth study test flashcard group)
             [ -n "$v" ] || v=$(rand_hex 24) ;;
    @isec)   v=$(first_env_value STUDYY_INTERNAL_SECRET auth study)
             [ -n "$v" ] || v=$(rand_hex 32) ;;
    @gsec)   v=$(first_env_value INTERNAL_SECRET group meeting)
             [ -n "$v" ] || v=$(rand_hex 32) ;;
    @admin)  v=$(rand_hex 12) ;;
    *)       v=$1 ;;
    esac
    printf '%s' "$v"
}

lan_ip() {
    local ip
    ip=$(hostname -I 2>/dev/null | awk '{print $1}')
    printf '%s' "${ip:-127.0.0.1}"
}

# Danh sach "KEY|gia-tri-mac-dinh" ma moi service BAT BUOC co. "@..." la gia tri tu sinh.
env_spec() {
    local svc=$1
    printf '%s\n' 'SPRING_PROFILES_ACTIVE|prod' "SERVER_PORT|$(port_of "$svc")"
    if [ "$svc" != meeting ]; then
        printf '%s\n' "DB_URL|jdbc:postgresql://$DB_HOST:$DB_PORT/$DB_NAME" \
            "DB_USERNAME|$DB_USER" 'DB_PASSWORD|@dbpass'
    fi
    printf '%s\n' 'JWT_SECRET_BASE64|@jwt'
    [ "$svc" = auth ] || printf '%s\n' 'AUTH_BASE_URL|http://127.0.0.1:8081'
    case "$svc" in
    auth)
        printf '%s\n' 'TOTP_ISSUER|StudyY' 'ADMIN_USERNAME|admin' 'ADMIN_PASSWORD|@admin' \
            'STUDYY_INTERNAL_SECRET|@isec'
        ;;
    study)
        printf '%s\n' 'STUDYY_INTERNAL_SECRET|@isec'
        ;;
    group)
        printf '%s\n' 'INTERNAL_SECRET|@gsec'
        [ -f "$ENVDIR/fcm.json" ] && printf '%s\n' "FCM_CREDENTIALS_FILE|$ENVDIR/fcm.json"
        ;;
    meeting)
        printf '%s\n' 'INTERNAL_SECRET|@gsec' \
            "LIVEKIT_URL|${LIVEKIT_PUBLIC_URL:-ws://$(lan_ip):7880}" \
            'LIVEKIT_API_URL|http://127.0.0.1:7880' 'LIVEKIT_TOKEN_TTL_SECONDS|7200'
        ;;
    esac
    return 0
}

# Tuy chon (khong co thi tinh nang do tat): chi ghi khi nguoi dung dat bien luc TAO env.
optional_auth_env() {
    local k
    for k in GOOGLE_WEB_CLIENT_ID PASSKEY_RP_ID PASSKEY_ORIGINS; do
        [ -n "${!k:-}" ] && printf '%s|%s\n' "$k" "${!k}"
    done
    return 0
}

ensure_env_file() { # $1=service
    local svc=$1 key val created=0 spec f
    f="$ENVDIR/$svc.env"
    if [ ! -f "$f" ]; then
        if ! can_fix; then bad "thieu $f"; return 0; fi
        mkdir -p "$ENVDIR" && chmod 700 "$ENVDIR"
        ( umask 077; : > "$f" )
        created=1
    fi
    spec=$(env_spec "$svc"; if [ "$created" = 1 ] && [ "$svc" = auth ]; then optional_auth_env; fi)
    while IFS='|' read -r key val; do
        [ -n "$key" ] || continue
        [ -n "$(env_get "$f" "$key")" ] && continue
        if can_fix; then
            env_set "$f" "$key" "$(resolve_value "$val")"
            [ "$created" = 1 ] || note "$svc.env: them $key"
        else
            bad "$svc.env thieu $key"
        fi
    done <<< "$spec"
    if [ "$created" = 1 ]; then
        note "tao $f (secret ngau nhien, chmod 600)"
        [ "$svc" = auth ] && echo "         tai khoan trang quan tri: ADMIN_USERNAME / ADMIN_PASSWORD trong $f (doi neu can)"
    else
        say "$svc.env day du khoa"
    fi
    return 0
}

# Secret dung chung phai trung nhau giua cac service, neu khong chung se tra 401 / 403 lan nhau.
sync_secret() { # $1=KEY $2=service-goc $3...=service-dich
    local key=$1 ref=$2 ref_val t cur f
    shift 2
    ref_val=$(env_get "$ENVDIR/$ref.env" "$key")
    [ -n "$ref_val" ] || return 0
    for t in "$@"; do
        f="$ENVDIR/$t.env"
        cur=$(env_get "$f" "$key")
        [ -n "$cur" ] || continue
        if [ "$cur" = "$ref_val" ]; then continue; fi
        if can_fix; then
            env_set "$f" "$key" "$ref_val"
            note "$t.env: dong bo $key theo $ref.env"
        else
            bad "$key trong $t.env khac $ref.env"
        fi
    done
}

check_jwt_strength() {
    local v n
    v=$(env_get "$ENVDIR/auth.env" JWT_SECRET_BASE64)
    [ -n "$v" ] || return 0
    n=$(printf '%s' "$v" | base64 -d 2>/dev/null | wc -c | tr -d ' ')
    if [ "${n:-0}" -ge 32 ]; then say "JWT secret $n byte"; else warn "JWT_SECRET_BASE64 chi giai ma ra ${n:-0} byte (can >= 32)"; fi
}

# Module auth khong co application.properties trong git: nap tuy chinh rieng tu scripts/vps/env.
ensure_auth_extra() {
    local f="$ENVDIR/auth.extra.properties" ex
    ex="$REPO/backend/Authentication/authentication_backend/src/main/resources/application.example.properties"
    if [ -f "$f" ]; then say "auth.extra.properties"; return 0; fi
    if ! can_fix; then bad "thieu $f"; return 0; fi
    [ -f "$ex" ] || die "thieu mau $ex"
    mkdir -p "$ENVDIR"
    ( umask 077
      cat "$ex" > "$f"
      cat >> "$f" <<EOF

# --- them boi run.sh: access log Tomcat trong RAM (de dung "run.sh log") ---
server.tomcat.accesslog.enabled=true
server.tomcat.accesslog.directory=$ACCESSLOG_DIR
server.tomcat.accesslog.prefix=access
server.tomcat.accesslog.suffix=.log
server.tomcat.accesslog.file-date-format=yyyy-MM-dd
server.tomcat.accesslog.rotate=true
server.tomcat.accesslog.buffered=false
server.tomcat.accesslog.pattern=%t %{X-Real-IP}i %a "%r" %s %b %{ms}Tms "%{User-Agent}i"
EOF
    )
    note "tao $f tu application.example.properties"
}

step_env() {
    local svc
    for svc in $SVCS; do ensure_env_file "$svc"; done
    in_svcs auth && ensure_auth_extra
    sync_secret JWT_SECRET_BASE64 auth study test flashcard group meeting
    sync_secret STUDYY_INTERNAL_SECRET auth study
    sync_secret INTERNAL_SECRET group meeting
    sync_secret DB_PASSWORD auth study test flashcard group
    check_jwt_strength
    local gid
    gid=$(env_get "$ENVDIR/auth.env" GOOGLE_WEB_CLIENT_ID)
    if in_svcs auth && [ -f "$ENVDIR/auth.env" ] && [ -z "$gid" ]; then
        warn "auth.env chua co GOOGLE_WEB_CLIENT_ID: dang nhap Google tra 503 (them dong do roi chay lai)"
    fi
    if in_svcs auth && [ -f "$ENVDIR/auth.env" ] && [ -z "$(env_get "$ENVDIR/auth.env" PASSKEY_RP_ID)" ]; then
        warn "auth.env chua co PASSKEY_RP_ID: /auth/passkeys/* tra 503"
    fi
    if in_svcs group && [ -f "$ENVDIR/group.env" ]; then
        local fcm
        fcm=$(env_get "$ENVDIR/group.env" FCM_CREDENTIALS_FILE)
        if [ -z "$fcm" ]; then
            warn "chua co FCM: dat fcm.json vao $ENVDIR roi chay lai de bat thong bao day"
        elif [ ! -f "$fcm" ]; then
            warn "FCM_CREDENTIALS_FILE tro toi tep khong ton tai: $fcm (thong bao day bi tat)"
        fi
    fi
}

# ==================================================================
# JDK va cong cu
# ==================================================================

java_major() { "$1" -version 2>&1 | sed -n '1s/.*version "\([0-9][0-9]*\).*/\1/p'; }

jdk_home_ok() { # $1=JAVA_HOME
    local m
    [ -x "$1/bin/java" ] && [ -x "$1/bin/javac" ] || return 1
    m=$(java_major "$1/bin/java")
    [ -n "$m" ] && [ "$m" -ge 21 ] 2>/dev/null
}

select_jdk() { # in ra JAVA_HOME dung duoc, hoac khong in gi
    local c j
    if [ -n "${JAVA_HOME:-}" ] && jdk_home_ok "$JAVA_HOME"; then printf '%s' "$JAVA_HOME"; return 0; fi
    if command -v java >/dev/null 2>&1; then
        j=$(readlink -f "$(command -v java)" 2>/dev/null || command -v java)
        c=$(dirname "$(dirname "$j")")
        if jdk_home_ok "$c"; then printf '%s' "$c"; return 0; fi
    fi
    for c in /usr/lib/jvm/*; do
        [ -d "$c" ] || continue
        if jdk_home_ok "$c"; then printf '%s' "$c"; return 0; fi
    done
    return 0
}

APT_UPDATED=0
apt_install() { # $@ = goi
    command -v apt-get >/dev/null 2>&1 || die "khong co apt-get: tu cai tay cac goi: $*"
    if [ "$APT_UPDATED" = 0 ]; then
        as_root apt-get update -o DPkg::Lock::Timeout=300 -qq || die "apt-get update that bai"
        APT_UPDATED=1
    fi
    as_root env DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends \
        -o DPkg::Lock::Timeout=300 "$@" || die "apt-get install $* that bai"
}

pg_server_installed() { compgen -G "/usr/lib/postgresql/*/bin/postgres" >/dev/null 2>&1; }

step_packages() {
    local pkgs=() jh
    command -v curl    >/dev/null 2>&1 || pkgs+=(curl ca-certificates)
    command -v openssl >/dev/null 2>&1 || pkgs+=(openssl)
    command -v tar     >/dev/null 2>&1 || pkgs+=(tar)
    command -v gzip    >/dev/null 2>&1 || pkgs+=(gzip)
    jh=$(select_jdk)
    [ -n "$jh" ] || pkgs+=(openjdk-21-jdk-headless)
    if [ -n "$DB_NEEDED" ]; then
        if is_local_host "$DB_HOST"; then
            if ! command -v psql >/dev/null 2>&1 || ! pg_server_installed; then pkgs+=(postgresql); fi
        else
            command -v psql >/dev/null 2>&1 || pkgs+=(postgresql-client)
        fi
    fi
    command -v tmux >/dev/null 2>&1 || true   # tmux chi la tien ich, khong bat buoc

    if [ "${#pkgs[@]}" -gt 0 ]; then
        if can_fix; then
            echo "cai dat: ${pkgs[*]}"
            apt_install "${pkgs[@]}"
            note "da cai: ${pkgs[*]}"
        else
            bad "thieu goi: ${pkgs[*]}"
        fi
    fi

    jh=$(select_jdk)
    if [ -z "$jh" ]; then
        can_fix && die "da cai JDK nhung khong tim thay JDK 21 (apt khong co openjdk-21? hay cai JDK 21 tay roi dat JAVA_HOME)"
        return 0
    fi
    if [ "$(command -v java 2>/dev/null || true)" != "$jh/bin/java" ] || [ "${JAVA_HOME:-}" != "$jh" ]; then
        export JAVA_HOME="$jh"
        export PATH="$jh/bin:$PATH"
    fi
    say "JDK $(java_major "$jh/bin/java") tai $jh"
}

# ==================================================================
# PostgreSQL: server, role, database, bang
# ==================================================================

psql_app() {
    PGPASSWORD="$DB_PASS" PGCONNECT_TIMEOUT=5 psql -X -h "$DB_HOST" -p "$DB_PORT" \
        -U "$DB_USER" -d "$DB_NAME" -v ON_ERROR_STOP=1 -q "$@"
}

db_login_ok() { psql_app -Atc 'select 1' >/dev/null 2>&1; }

parse_jdbc() { # $1 = jdbc:postgresql://host:port/db?... -> DB_HOST DB_PORT DB_NAME
    local u=${1#jdbc:postgresql://} hp rest
    hp=${u%%/*}
    rest=${u#*/}
    DB_NAME=${rest%%\?*}
    DB_HOST=${hp%%:*}
    case "$hp" in *:*) DB_PORT=${hp##*:} ;; esac
}

load_db_params() { # nguon su that: env cua cac service da co
    local url user pass
    url=$(first_env_value DB_URL auth study test flashcard group)
    user=$(first_env_value DB_USERNAME auth study test flashcard group)
    pass=$(first_env_value DB_PASSWORD auth study test flashcard group)
    [ -z "$url" ] || parse_jdbc "$url"
    [ -z "$user" ] || DB_USER=$user
    DB_PASS=$pass
    case "$DB_NAME$DB_USER" in
    *[!a-z0-9_]*) die "ten database/role chi duoc gom a-z 0-9 _ (DB_NAME=$DB_NAME DB_USER=$DB_USER)" ;;
    esac
}

pg_start_local() {
    pg_isready -q -h "$DB_HOST" -p "$DB_PORT" 2>/dev/null && return 0
    if [ -d /run/systemd/system ]; then
        as_root systemctl enable --now postgresql >/dev/null 2>&1 || true
    else
        as_root service postgresql start >/dev/null 2>&1 || true
    fi
    local i
    for i in $(seq 1 30); do
        pg_isready -q -h "$DB_HOST" -p "$DB_PORT" 2>/dev/null && return 0
        sleep 1
    done
    return 1
}

pg_sql() { # $1 = cau SQL (truyen bien pw qua -v), chay bang superuser
    printf '%s\n' "$1" | pg_admin psql -X -q -v ON_ERROR_STOP=1 -v "pw=$DB_PASS" -f -
}

pg_scalar() { printf '%s\n' "$1" | pg_admin psql -X -Atq -f - 2>/dev/null; }

unit_of() { case "$1" in auth) echo auth ;; study) echo study ;; test) echo test ;; group) echo group ;; flashcard) echo flashcard ;; esac; }

unit_tables() {
    case "$1" in
    auth)      echo "public.users public.auth_sessions public.recovery_codes public.admin_audit_log public.passkey_credentials public.user_avatars" ;;
    study)     echo "study.study_sessions study.study_session_segments study.study_goals study.schedule_events" ;;
    test)      echo "test.tests test.test_questions test.test_question_options test.test_attempts test.test_attempt_answers" ;;
    group)     echo "grp.study_groups grp.group_members grp.group_blocks grp.group_messages grp.group_message_files grp.device_tokens" ;;
    flashcard) echo "study.flashcard_folders study.flashcard_sets study.flashcards study.flashcard_progress study.flashcard_study_results study.flashcard_images" ;;
    esac
}

unit_dir() {
    case "$1" in
    auth)      echo "$REPO/backend/Authentication/authentication_backend/database" ;;
    study)     echo "$REPO/backend/Time/outside_study+summary_time/database" ;;
    test)      echo "$REPO/backend/Test/test_backend/database" ;;
    group)     echo "$REPO/backend/Group/group_backend/database" ;;
    flashcard) echo "$REPO/backend/Flashcard/flashcard_backend/database" ;;
    esac
}

apply_sql() { # $1=tep
    [ -f "$1" ] || die "thieu tep SQL: $1"
    psql_app -f "$1" || die "nap SQL that bai: $1"
}

# Tap bang hien co (schema:bang) cua database ung dung.
existing_tables() {
    psql_app -Atc "select table_schema||'.'||table_name from information_schema.tables where table_schema in ('public','study','test','grp')"
}

unit_missing() { # $1=unit $2=danh sach bang hien co
    local t out=""
    for t in $(unit_tables "$1"); do
        case $'\n'"$2"$'\n' in *$'\n'"$t"$'\n'*) ;; *) out="$out $t" ;; esac
    done
    printf '%s' "${out# }"
}

step_database() {
    load_db_params
    local svc u units="" have missing d

    if is_local_host "$DB_HOST"; then
        if ! pg_isready -q -h "$DB_HOST" -p "$DB_PORT" 2>/dev/null; then
            if can_fix; then
                pg_start_local || die "PostgreSQL khong len o $DB_HOST:$DB_PORT (cong khac 5432 thi tu tao cluster va chay lai)"
                note "da bat PostgreSQL"
            else
                bad "PostgreSQL khong chay o $DB_HOST:$DB_PORT"; return 0
            fi
        fi
    fi

    if ! db_login_ok; then
        if ! can_fix; then bad "khong dang nhap duoc $DB_USER@$DB_HOST:$DB_PORT/$DB_NAME"; return 0; fi
        is_local_host "$DB_HOST" || die "khong dang nhap duoc database ngoai $DB_HOST:$DB_PORT (kiem tra DB_URL/DB_USERNAME/DB_PASSWORD)"
        [ -n "$DB_PASS" ] || die "chua co DB_PASSWORD trong env"
        if [ "$(pg_scalar "select 1 from pg_roles where rolname='$DB_USER'")" = 1 ]; then
            pg_sql "ALTER ROLE $DB_USER LOGIN PASSWORD :'pw';" || die "khong dat duoc mat khau role $DB_USER (can root/sudo)"
            note "role $DB_USER: dat lai mat khau theo env"
        else
            pg_sql "CREATE ROLE $DB_USER LOGIN PASSWORD :'pw';" || die "khong tao duoc role $DB_USER (can root/sudo)"
            note "tao role $DB_USER"
        fi
        if [ "$(pg_scalar "select 1 from pg_database where datname='$DB_NAME'")" != 1 ]; then
            pg_sql "CREATE DATABASE $DB_NAME OWNER $DB_USER ENCODING 'UTF8' TEMPLATE template0;" \
                || die "khong tao duoc database $DB_NAME"
            note "tao database $DB_NAME"
        fi
        db_login_ok || die "van khong dang nhap duoc $DB_USER@$DB_HOST:$DB_PORT/$DB_NAME (xem pg_hba.conf: 127.0.0.1 can scram-sha-256/md5)"
    fi
    say "dang nhap $DB_USER@$DB_HOST:$DB_PORT/$DB_NAME"

    # flashcard dung chung schema study cua Time
    for svc in $SVCS; do
        u=$(unit_of "$svc")
        [ -n "$u" ] || continue
        case " $units " in *" $u "*) ;; *) units="$units $u" ;; esac
        if [ "$u" = flashcard ]; then case " $units " in *" study "*) ;; *) units=" study$units" ;; esac; fi
    done

    have=$(existing_tables)
    for u in auth study test group flashcard; do
        case " $units " in *" $u "*) ;; *) continue ;; esac
        missing=$(unit_missing "$u" "$have")
        if [ -z "$missing" ]; then say "bang $u day du"; continue; fi
        if ! can_fix; then bad "thieu bang ($u): $missing"; continue; fi
        d=$(unit_dir "$u")
        case "$u" in
        auth)  apply_sql "$d/schema.sql" ;;
        study) apply_sql "$d/scheme.sql" ;;
        test)  apply_sql "$d/schema.sql" ;;
        group) apply_sql "$d/schema.sql" ;;
        flashcard)
            case " $missing " in
            *" study.flashcards "*)
                apply_sql "$d/migrate_v9_flashcards.sql"
                apply_sql "$d/migrate_v10_flashcard_images.sql"
                apply_sql "$d/migrate_v11_flashcards_public.sql"
                ;;
            *) apply_sql "$d/migrate_v10_flashcard_images.sql" ;;
            esac
            ;;
        esac
        have=$(existing_tables)
        missing=$(unit_missing "$u" "$have")
        [ -z "$missing" ] || die "nap schema $u xong nhung van thieu: $missing"
        note "nap schema $u"
    done
}

# ==================================================================
# LiveKit
# ==================================================================

lk_bin() {
    if [ -x "$LIVEKIT_BIN" ]; then printf '%s' "$LIVEKIT_BIN"; return 0; fi
    command -v livekit-server 2>/dev/null || true
}

lk_arch() {
    case "$(uname -m)" in
    x86_64|amd64) echo amd64 ;; aarch64|arm64) echo arm64 ;; armv7l|armv7) echo armv7 ;;
    *) return 1 ;;
    esac
}

lk_install_binary() {
    local arch base name tmp expected actual bin
    arch=$(lk_arch) || die "kien truc $(uname -m) khong co ban LiveKit; tu cai livekit-server"
    base="https://github.com/livekit/livekit/releases/download/v$LIVEKIT_VERSION"
    name="livekit_${LIVEKIT_VERSION}_linux_${arch}.tar.gz"
    tmp=$(mktemp -d)
    echo "tai LiveKit $LIVEKIT_VERSION ($arch)..."
    curl -fsSL --retry 3 --connect-timeout 15 -o "$tmp/$name" "$base/$name" || { rm -rf "$tmp"; die "khong tai duoc $base/$name"; }
    curl -fsSL --retry 3 --connect-timeout 15 -o "$tmp/checksums.txt" "$base/checksums.txt" || { rm -rf "$tmp"; die "khong tai duoc checksums.txt"; }
    expected=$(awk -v f="$name" '$2==f {print $1}' "$tmp/checksums.txt")
    actual=$(sha256sum "$tmp/$name" | cut -d' ' -f1)
    if [ -z "$expected" ] || [ "$expected" != "$actual" ]; then
        rm -rf "$tmp"
        die "sha256 cua $name khong khop checksums.txt (mong doi '${expected:-?}', thuc te $actual)"
    fi
    tar -xzf "$tmp/$name" -C "$tmp" || { rm -rf "$tmp"; die "giai nen $name that bai"; }
    bin=$(find "$tmp" -type f -name livekit-server | head -1)
    [ -n "$bin" ] || { rm -rf "$tmp"; die "goi $name khong co livekit-server"; }
    as_root mkdir -p "$(dirname "$LIVEKIT_BIN")" || { rm -rf "$tmp"; die "khong tao duoc thu muc cho $LIVEKIT_BIN"; }
    as_root install -m 755 "$bin" "$LIVEKIT_BIN" || { rm -rf "$tmp"; die "khong cai duoc $LIVEKIT_BIN"; }
    rm -rf "$tmp"
}

lk_conf_read() { # in noi dung livekit.yaml (co the can root), rong neu khong doc duoc
    if [ -r "$LIVEKIT_CONF" ]; then cat "$LIVEKIT_CONF"; else as_root cat "$LIVEKIT_CONF" 2>/dev/null || true; fi
}

lk_conf_first_key() { # in "KEY<TAB>SECRET" dau tien duoi "keys:"
    awk '/^keys:/ {f=1; next}
         f && /^[^ \t#]/ {f=0}
         f && NF && $0 !~ /^[ \t]*#/ {
             line=$0; sub(/^[ \t]+/, "", line)
             n=index(line, ":"); if (n==0) next
             k=substr(line,1,n-1); v=substr(line,n+1); gsub(/^[ \t]+|[ \t]+$/, "", v)
             print k "\t" v; exit }'
}

lk_user_exists() { id livekit >/dev/null 2>&1; }

lk_write_conf() { # $1=key $2=secret
    local tmp grp=root
    tmp=$(mktemp)
    cat > "$tmp" <<EOF
# tao boi scripts/vps/run.sh. LiveKit chi nghe 127.0.0.1; dua ra ngoai qua tunnel/proxy (wss).
port: 7880
bind_addresses:
  - 127.0.0.1
rtc:
  tcp_port: 7881
  udp_port: 7882
  use_external_ip: true
keys:
  $1: $2
logging:
  level: info
EOF
    lk_user_exists && grp=livekit
    as_root mkdir -p "$(dirname "$LIVEKIT_CONF")" || { rm -f "$tmp"; die "khong tao duoc thu muc $(dirname "$LIVEKIT_CONF")"; }
    as_root install -m 640 -o root -g "$grp" "$tmp" "$LIVEKIT_CONF" || { rm -f "$tmp"; die "khong ghi duoc $LIVEKIT_CONF"; }
    rm -f "$tmp"
}

lk_systemd() { [ -d /run/systemd/system ] && command -v systemctl >/dev/null 2>&1; }

lk_healthy() { curl -s -o /dev/null --connect-timeout 1 --max-time 3 "http://127.0.0.1:7880/" 2>/dev/null; }

lk_wait() {
    local i
    for i in $(seq 1 20); do lk_healthy && return 0; sleep 1; done
    return 1
}

lk_start_nohup() {
    local bin pid
    bin=$(lk_bin)
    if [ -f "$RUNPID/livekit.pid" ] && kill -0 "$(cat "$RUNPID/livekit.pid")" 2>/dev/null; then return 0; fi
    nohup "$bin" --config "$LIVEKIT_CONF" >> "$LOGDIR/livekit.out" 2>&1 &
    pid=$!
    echo "$pid" > "$RUNPID/livekit.pid"
}

lk_service_unit() {
    cat <<EOF
[Unit]
Description=LiveKit SFU
After=network.target

[Service]
User=livekit
Group=livekit
ExecStart=$(lk_bin) --config $LIVEKIT_CONF
Restart=always
RestartSec=5
MemoryMax=600M
LimitNOFILE=65535
NoNewPrivileges=true
PrivateTmp=true

[Install]
WantedBy=multi-user.target
EOF
}

lk_ensure_running() {
    if lk_healthy; then say "LiveKit tra loi o 127.0.0.1:7880"; return 0; fi
    if ! can_fix; then bad "LiveKit khong chay (127.0.0.1:7880)"; return 0; fi
    if lk_systemd; then
        if ! systemctl cat livekit >/dev/null 2>&1; then
            lk_user_exists || as_root useradd --system --no-create-home --shell /usr/sbin/nologin livekit \
                || die "khong tao duoc user livekit"
            # doi nhom doc duoc yaml khi user vua duoc tao
            [ -f "$LIVEKIT_CONF" ] && as_root chgrp livekit "$LIVEKIT_CONF" 2>/dev/null || true
            local tmp
            tmp=$(mktemp)
            lk_service_unit > "$tmp"
            as_root install -m 644 "$tmp" /etc/systemd/system/livekit.service || { rm -f "$tmp"; die "khong ghi duoc livekit.service"; }
            rm -f "$tmp"
            as_root systemctl daemon-reload
            note "tao livekit.service"
        fi
        as_root systemctl enable --now livekit >/dev/null 2>&1 || die "khong bat duoc livekit.service (journalctl -u livekit)"
    else
        mkdir -p "$LOGDIR" "$RUNPID"
        lk_start_nohup
    fi
    lk_wait || die "LiveKit khong tra loi sau khi bat (xem journalctl -u livekit hoac $LOGDIR/livekit.out)"
    note "da bat LiveKit"
}

lk_firewall() {
    [ "${OPEN_FIREWALL:-1}" = 0 ] && return 0
    command -v ufw >/dev/null 2>&1 || return 0
    local st rule
    st=$(as_root ufw status 2>/dev/null || true)
    case "$st" in *"Status: active"*) ;; *) return 0 ;; esac
    for rule in 7881/tcp 7882/udp; do
        case "$st" in *"$rule"*) continue ;; esac
        if can_fix; then
            as_root ufw allow "$rule" >/dev/null && note "ufw: mo $rule cho LiveKit (OPEN_FIREWALL=0 de tat)"
        else
            warn "ufw dang bat nhung chua mo $rule (media LiveKit se khong toi duoc)"
        fi
    done
}

step_livekit() {
    local mf="$ENVDIR/meeting.env" api ek es yk ys pair conf
    [ "${SKIP_LIVEKIT:-0}" = 1 ] && { say "bo qua LiveKit (SKIP_LIVEKIT=1)"; return 0; }
    [ -f "$mf" ] || { can_fix && die "thieu $mf"; return 0; }

    api=$(env_get "$mf" LIVEKIT_API_URL)
    api=${api:-http://127.0.0.1:7880}
    case "$api" in
    http://127.0.0.1:*|http://localhost:*) ;;
    *)
        if curl -s -o /dev/null --connect-timeout 3 --max-time 5 "$api" 2>/dev/null; then
            say "LiveKit ngoai: $api tra loi"
        else
            warn "LiveKit ngoai $api khong tra loi"
        fi
        return 0
        ;;
    esac

    # 1. binary
    if [ -z "$(lk_bin)" ]; then
        if can_fix; then lk_install_binary; note "da cai livekit-server $LIVEKIT_VERSION ($LIVEKIT_BIN)"
        else bad "thieu livekit-server"; fi
    else
        say "livekit-server: $(lk_bin)"
    fi

    # 2. livekit.yaml <-> LIVEKIT_API_KEY/SECRET (hai ben phai khop; neu da co yaml thi yaml thang)
    ek=$(env_get "$mf" LIVEKIT_API_KEY); es=$(env_get "$mf" LIVEKIT_API_SECRET)
    conf=$(lk_conf_read)
    if [ -z "$conf" ] && { [ -e "$LIVEKIT_CONF" ] || as_root test -e "$LIVEKIT_CONF" 2>/dev/null; }; then
        # Tep ton tai nhung khong doc duoc / rong: khong bao gio ghi de.
        warn "khong doc duoc $LIVEKIT_CONF (can root) hoac tep rong; giu nguyen, khong ghi de"
    elif [ -z "$conf" ]; then
        if can_fix; then
            if [ -z "$ek" ] || [ -z "$es" ]; then ek="API$(rand_hex 8)"; es=$(rand_hex 24); fi
            lk_write_conf "$ek" "$es"
            note "tao $LIVEKIT_CONF"
        else
            bad "thieu $LIVEKIT_CONF"
        fi
    else
        pair=$(printf '%s\n' "$conf" | lk_conf_first_key)
        yk=${pair%%$'\t'*}; ys=${pair#*$'\t'}
        if [ -z "$pair" ]; then
            warn "$LIVEKIT_CONF khong co muc keys: LiveKit se khong ky/nhan token"
        elif [ "$yk" = "$ek" ] && [ "$ys" = "$es" ]; then
            say "livekit.yaml khop meeting.env"
        elif can_fix; then
            env_set "$mf" LIVEKIT_API_KEY "$yk"; env_set "$mf" LIVEKIT_API_SECRET "$ys"
            ek=$yk; es=$ys
            note "meeting.env: dong bo LIVEKIT_API_KEY/SECRET theo $LIVEKIT_CONF"
        else
            bad "LIVEKIT_API_KEY/SECRET trong meeting.env khac $LIVEKIT_CONF"
        fi
    fi
    if can_fix; then
        [ -n "$(env_get "$mf" LIVEKIT_API_KEY)" ] || { env_set "$mf" LIVEKIT_API_KEY "$ek"; env_set "$mf" LIVEKIT_API_SECRET "$es"; note "meeting.env: them LIVEKIT_API_KEY/SECRET"; }
    fi

    # 3. dang chay
    if [ -n "$(lk_bin)" ] && [ -n "$(lk_conf_read)" ]; then lk_ensure_running; fi
    lk_firewall

    case "$(env_get "$mf" LIVEKIT_URL)" in
    wss://*) ;;
    *) warn "LIVEKIT_URL=$(env_get "$mf" LIVEKIT_URL) khong phai wss://: app Android can wss (dat LIVEKIT_PUBLIC_URL khi tao env, hoac sua meeting.env sau khi co tunnel/TLS)" ;;
    esac
}

# ==================================================================
# Build JAR
# ==================================================================

build_one() {
    local svc=$1 jar module
    jar=$(jar_of "$svc") || { echo "service la: $ORDER" >&2; return 2; }
    module="${jar%/target/*}"
    if ! command -v java >/dev/null 2>&1 || ! command -v javac >/dev/null 2>&1; then
        echo "can JDK 21 de build; chay: bash run.sh setup" >&2
        return 1
    fi
    [ -f "$module/mvnw" ] && [ -f "$module/pom.xml" ] || {
        echo "thieu mvnw hoac pom.xml: $module" >&2
        return 1
    }
    # Repo chep tu Windows (git autocrlf) co the lam mvnw mang CRLF: bash bao "\r: command not found".
    if grep -q $'\r' "$module/mvnw" 2>/dev/null; then
        sed -i 's/\r$//' "$module/mvnw" && echo "da doi mvnw cua $svc tu CRLF sang LF"
    fi
    echo "dang build $svc bang Maven Wrapper (bo qua chay test)..."
    if ! (cd "$module" && bash ./mvnw -B -ntp -DskipTests package); then
        echo "LOI build $svc; xem log Maven o tren" >&2
        return 1
    fi
    [ -s "$jar" ] || { echo "build xong nhung thieu JAR: $jar" >&2; return 1; }
    src_hash "$module" > "$(stamp_of "$module")"
    echo "da build $svc: $jar"
}

# Hash noi dung ma nguon (khong dung gio sua tep: git pull doi gio du noi dung khong doi).
src_hash() { # $1=thu muc module
    (
        cd "$1" || exit 0
        { find src pom.xml -type f -print0 2>/dev/null || true; } \
            | LC_ALL=C sort -z | { xargs -0 sha256sum 2>/dev/null || true; } | sha256sum | cut -d' ' -f1
    )
}

stamp_of() { printf '%s/target/.run-sh-src.sha256' "$1"; }

# Chi coi la cu khi JAR do chinh run.sh build (co dau hash) va ma nguon da doi sau do.
# JAR khong co dau (build tay, deploy.sh...) duoc tin la dung, khong tu build lai.
jar_stale() { # $1=jar
    local module stamp
    module="${1%/target/*}"
    stamp=$(stamp_of "$module")
    [ -f "$stamp" ] || return 1
    [ "$(cat "$stamp")" != "$(src_hash "$module")" ]
}

service_healthy() { # $1=cong
    curl --fail --silent --connect-timeout 1 --max-time 3 "http://127.0.0.1:$1/api/v1/health" >/dev/null 2>&1
}

# Thieu / rong -> build. Ma nguon da doi sau lan build cua run.sh: build lai neu service chua chay;
# dang chay thi chi nhac (thay JAR duoi chan mot JVM dang chay co the lam no loi).
ensure_jar() {
    local svc=$1 jar
    jar=$(jar_of "$svc") || return 2
    if [ ! -s "$jar" ]; then
        if ! can_fix; then bad "thieu JAR $svc"; return 0; fi
        echo "thieu JAR $svc, tu dong build..."
        build_one "$svc"
        return
    fi
    if jar_stale "$jar"; then
        if service_healthy "$(port_of "$svc")"; then
            warn "$svc: ma nguon da doi sau lan build nhung service dang chay ban cu; chay: bash run.sh stop && bash run.sh build $svc && bash run.sh start"
        elif can_fix; then
            echo "ma nguon $svc da doi sau lan build, build lai..."
            build_one "$svc"
        else
            warn "$svc: ma nguon da doi sau lan build (setup se build lai)"
        fi
    else
        say "JAR $svc"
    fi
}

step_jars() {
    local svc
    for svc in $SVCS; do ensure_jar "$svc" || exit 1; done
}

# ==================================================================
# Dieu phoi setup / check
# ==================================================================

DB_NEEDED=""
SVCS=""

bootstrap() { # $1 = setup|check ; $2... = service can chuan bi
    MODE=$1; shift
    SVCS="$*"
    PROBLEMS=0 WARNINGS=0 CHANGES=0
    local svc
    DB_NEEDED=""
    for svc in $SVCS; do [ "$svc" = meeting ] || DB_NEEDED=1; done

    # Nhieu cua so tmux cung goi: chay lan luot de khong tranh apt / tao DB / sinh secret.
    if [ "$MODE" = setup ] && command -v flock >/dev/null 2>&1; then
        exec 9> "$HERE/.setup.lock"
        flock -w 1800 9 || die "khong lay duoc khoa $HERE/.setup.lock"
    fi

    # Mac dinh cho env moi; env da co (neu co) se ghi de trong load_db_params.
    step_packages
    step_env
    if [ -n "$DB_NEEDED" ]; then
        [ "$PROBLEMS" -eq 0 ] || [ "$MODE" = check ] || die "env chua hop le"
        if [ -z "$(first_env_value DB_PASSWORD auth study test flashcard group)" ]; then
            if [ "$MODE" = check ]; then bad "chua co DB_PASSWORD"; else die "chua co DB_PASSWORD"; fi
        else
            step_database
        fi
    fi
    in_svcs meeting && step_livekit
    step_jars

    # Tra khoa de cac JVM con (nohup / exec java) khong giu khoa suot thoi gian chay.
    exec 9>&-
    return 0
}

print_summary() {
    echo
    if [ "$PROBLEMS" -gt 0 ]; then
        echo "KET QUA: con $PROBLEMS muc thieu, $WARNINGS canh bao. Chay: bash $0 setup"
        return 1
    fi
    echo "KET QUA: san sang ($CHANGES thay doi, $WARNINGS canh bao)."
    return 0
}

run_setup_cmd() { # setup | check
    VERBOSE=1
    bootstrap "$1" $ORDER
    print_summary
}

implicit_setup() { # $@ = service
    [ "${STUDYY_SKIP_SETUP:-0}" = 1 ] && { SVCS="$*"; MODE=setup; step_jars; return 0; }
    VERBOSE=0
    bootstrap setup "$@"
}

# ==================================================================
# Chay service
# ==================================================================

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
    implicit_setup "$svc"
    [ -f "$ENVDIR/$svc.env" ] || { echo "thieu $ENVDIR/$svc.env" >&2; exit 1; }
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
        if service_healthy "$port"; then
            echo "OK      $svc :$port"
            return 0
        fi
        sleep 2
    done

    echo "LOI     $svc :$port — xem $LOGDIR/$svc.out" >&2
    [ -f "$LOGDIR/$svc.out" ] && tail -n 15 "$LOGDIR/$svc.out" >&2
    return 1
}

port_owner() { # $1=cong -> mo ta tien trinh dang nghe, rong neu khong ai / khong biet
    command -v ss >/dev/null 2>&1 || return 0
    ss -ltnp 2>/dev/null | awk -v p=":$1" '$4 ~ p"$" {print $NF; exit}'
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

start_all() {
    local svc port jar owner
    implicit_setup $ORDER
    for svc in $ORDER; do
        [ -f "$ENVDIR/$svc.env" ] || { echo "thieu $ENVDIR/$svc.env" >&2; exit 1; }
    done
    # Neu LiveKit khong chay bang systemd thi run.sh tu giu no song cung cac service.
    if [ "${SKIP_LIVEKIT:-0}" != 1 ] && ! lk_systemd && [ -n "$(lk_bin)" ] && [ -f "$LIVEKIT_CONF" ] && ! lk_healthy; then
        lk_start_nohup && lk_wait && echo "OK      livekit :7880" || echo "CANH BAO LiveKit khong len" >&2
    fi
    for svc in $ORDER; do
        port=$(port_of "$svc")
        jar=$(jar_of "$svc")

        # Không tạo thêm JVM nếu service này đã sẵn sàng. Điều này làm cho
        # `start` an toàn khi chạy lại sau SSH disconnect hoặc deploy lỗi.
        if service_healthy "$port"; then
            echo "da san sang $svc :$port"
            continue
        fi

        owner=$(port_owner "$port")
        if [ -n "$owner" ]; then
            echo "LOI     cong $port dang bi chiem boi $owner nhung khong tra loi /health; dung tien trinh do roi chay lai" >&2
            exit 1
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
}

# Cho phep test "source" file nay de goi tung ham ma khong chay lenh nao.
if [ "${RUN_SH_SOURCE_ONLY:-0}" = 1 ]; then
    return 0 2>/dev/null || exit 0
fi

case "$CMD" in
setup|check)
    run_setup_cmd "$CMD"
    ;;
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
    run_one "$CMD"
    ;;
start)
    start_all
    ;;
stop)
    for svc in $ORDER; do
        if [ -f "$RUNPID/$svc.pid" ]; then
            kill "$(cat "$RUNPID/$svc.pid")" 2>/dev/null || true
            rm -f "$RUNPID/$svc.pid"
            echo "da dung $svc"
        fi
    done
    # Chi dung LiveKit do chinh run.sh bat (nohup); LiveKit cua systemd de nguyen.
    if [ -f "$RUNPID/livekit.pid" ]; then
        kill "$(cat "$RUNPID/livekit.pid")" 2>/dev/null || true
        rm -f "$RUNPID/livekit.pid"
        echo "da dung livekit"
    fi
    ;;
status)
    for svc in $ORDER; do
        port=$(port_of "$svc")
        printf '%-10s :%s  ' "$svc" "$port"
        curl -s -o /dev/null -w '%{http_code}\n' "http://127.0.0.1:$port/api/v1/health" || echo down
    done
    printf '%-10s :%s  ' livekit 7880
    curl -s -o /dev/null -w '%{http_code}\n' "http://127.0.0.1:7880/" || echo down
    ;;
*)
    echo "Dung:"
    echo "  bash run.sh setup                                        # cai dat / sua moi truong (idempotent)"
    echo "  bash run.sh check                                        # chi kiem tra, khong sua"
    echo "  bash run.sh <auth|study|test|flashcard|group|meeting>   # setup + chay 1 service (tmux)"
    echo "  bash run.sh start|stop|status                            # setup + chay ca 6 (nohup)"
    echo "  bash run.sh build [service]                             # build lai, khong chay"
    echo "  bash run.sh log [all|login]                             # xem access log"
    exit 2
    ;;
esac
