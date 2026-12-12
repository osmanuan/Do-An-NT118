# Chạy StudyY trên một máy Linux bất kỳ (6 service + LiveKit)

Một lệnh đủ để đưa máy mới đến lúc chạy được:

```bash
sudo bash scripts/vps/run.sh setup      # cài đặt / sửa môi trường, chạy lại bao nhiêu lần cũng được
bash scripts/vps/run.sh start           # chạy cả 6 service
bash scripts/vps/run.sh status
```

`run.sh` **chỉ làm phần còn thiếu** và không ghi đè thứ đã có: chạy lại trên máy đang hoạt động
không đổi gì. Chưa làm: tunnel, HTTPS, tên miền (xem mục cuối).

## `setup` làm gì

| Bước | Kiểm tra | Nếu thiếu thì |
| --- | --- | --- |
| Công cụ | JDK ≥ 21, `curl`, `openssl`, `tar`, PostgreSQL | `apt install` (`openjdk-21-jdk-headless`, `postgresql`...) |
| PostgreSQL | server chạy, role `studyy_app`, database `studyy_dtb`, đăng nhập được | bật server, tạo role và database, đặt mật khẩu theo `.env` |
| Bảng | đủ 27 bảng ở 4 schema (`public`, `study`, `test`, `grp`) | nạp đúng tệp SQL của nhóm còn thiếu (các tệp đều idempotent) |
| `env/*.env` | đủ khoá bắt buộc cho từng service | sinh khoá còn thiếu: JWT, mật khẩu DB, secret nội bộ, tài khoản admin |
| Secret dùng chung | JWT, mật khẩu DB, `STUDYY_INTERNAL_SECRET`, `INTERNAL_SECRET` giống nhau giữa các service | đồng bộ theo giá trị ở `auth.env` / `group.env` |
| `auth.extra.properties` | có tệp | tạo từ `application.example.properties` + access log trong RAM |
| LiveKit | binary, `livekit.yaml` khớp `LIVEKIT_API_KEY/SECRET`, đang chạy | tải binary (kiểm `sha256`), sinh khoá, tạo `livekit.service`, bật, mở `ufw` |
| JAR | có `target/*.jar` | build bằng Maven Wrapper; build lại khi mã nguồn đã đổi |

Hai lệnh liên quan:

```bash
bash scripts/vps/run.sh check    # chỉ KIỂM TRA, không sửa gì; thoát khác 0 nếu còn thiếu
bash scripts/vps/run.sh setup    # sửa; in từng dòng DA SUA / CANH BAO / THIEU
```

`start` và `bash run.sh <service>` tự gọi `setup` cho đúng các service cần chạy. Bỏ qua bằng
`STUDYY_SKIP_SETUP=1` (vẫn build JAR còn thiếu). Nhiều cửa sổ tmux cùng chạy `setup` được xếp hàng
bằng một khoá tệp, không giẫm lên nhau.

### Cần quyền root khi nào

`apt`, PostgreSQL (tạo role/database qua tài khoản `postgres`), cài LiveKit và `ufw` cần root hoặc
`sudo` không hỏi mật khẩu. Không có quyền thì `setup` dừng và in đúng lệnh cần chạy lại. Phần chỉ sửa tệp
trong repo (`env/`, JAR) không cần root.

## Cấu hình sinh ra

`env/` chỉ chứa dữ liệu thật trên máy, repo không chứa chúng (`*.env` bị `.gitignore`); tệp tạo mới có
`chmod 600`, thư mục `chmod 700`.

| Tệp | Nội dung chính |
| --- | --- |
| `auth.env` | DB, `JWT_SECRET_BASE64`, `STUDYY_INTERNAL_SECRET`, `ADMIN_USERNAME`/`ADMIN_PASSWORD`, `TOTP_ISSUER` |
| `study.env` | DB, JWT, `STUDYY_INTERNAL_SECRET`, `AUTH_BASE_URL` |
| `test.env`, `flashcard.env` | DB, JWT, `AUTH_BASE_URL` |
| `group.env` | DB, JWT, `INTERNAL_SECRET`, `FCM_CREDENTIALS_FILE` (nếu có `fcm.json`) |
| `meeting.env` | JWT, `INTERNAL_SECRET`, `LIVEKIT_URL`, `LIVEKIT_API_URL`, `LIVEKIT_API_KEY/SECRET` |

**Máy đã có sẵn `.env`:** `setup` đọc chúng, chỉ thêm khoá thiếu và chỉnh lại secret lệch nhau. Lấy `.env`
từ bản cài cũ bằng `sudo bash scripts/vps/export-env.sh` (in số giá trị JWT khác nhau, phải là 1).

**Giữ nguyên khi chạy lại:** mọi giá trị đã có. `setup` không bao giờ ghi đè `.env` hoặc `livekit.yaml`
đang dùng; khi `livekit.yaml` và `meeting.env` lệch nhau thì **`livekit.yaml` thắng**, vì thay khoá của một
LiveKit đang chạy sẽ làm các phòng họp đang mở rớt.

### Những thứ không tự sinh được (chỉ cảnh báo)

`setup` báo `CANH BAO` và tính năng đó tắt cho đến khi bạn cung cấp:

| Thiếu | Hậu quả | Cách bổ sung |
| --- | --- | --- |
| `GOOGLE_WEB_CLIENT_ID` | `/auth/oauth/google` trả 503 | thêm vào `auth.env`, hoặc đặt biến này lúc **tạo** env |
| `PASSKEY_RP_ID` | `/auth/passkeys/*` trả 503 | như trên (kèm `PASSKEY_ORIGINS`) |
| `env/fcm.json` | không gửi thông báo đẩy | chép khoá dịch vụ Firebase vào `env/fcm.json`, chạy lại `setup` |
| `wss://` cho LiveKit | app Android không vào phòng họp được | đặt `LIVEKIT_PUBLIC_URL=wss://...` lúc tạo env, hoặc sửa `LIVEKIT_URL` trong `meeting.env` |

Ví dụ tạo máy mới có sẵn các giá trị này:

```bash
GOOGLE_WEB_CLIENT_ID=xxxx.apps.googleusercontent.com PASSKEY_RP_ID=example.com \
LIVEKIT_PUBLIC_URL=wss://lk.example.com sudo -E bash scripts/vps/run.sh setup
```

## LiveKit

`run.sh` dùng LiveKit có sẵn nếu máy đã có (`/usr/local/bin/livekit-server`, `/etc/livekit/livekit.yaml`,
service `livekit`). Nếu chưa, `setup` tải bản `LIVEKIT_VERSION` (mặc định `1.13.11`) từ GitHub, **kiểm
`sha256` với `checksums.txt` trước khi cài**, tạo `livekit.yaml` (chỉ nghe `127.0.0.1:7880`), `livekit.service`
chạy bằng user `livekit` và mở `ufw` cho `7881/tcp` và `7882/udp` (tắt bằng `OPEN_FIREWALL=0`).

Máy không có systemd (container) thì `start` tự giữ LiveKit chạy bằng `nohup`, `stop` dừng nó.
`LIVEKIT_API_URL` trỏ ra máy khác (không phải `127.0.0.1`) thì `setup` chỉ kiểm tra nó trả lời, không cài gì.
Bỏ qua hoàn toàn bằng `SKIP_LIVEKIT=1`.

> LiveKit chỉ nghe `127.0.0.1:7880` nên **app không kết nối trực tiếp được**; cần tunnel hoặc reverse proxy
> `wss://` trỏ vào cổng này. Đó là phần chưa làm ở đây.

## Chạy

```bash
bash scripts/vps/run.sh start          # setup + cả 6, nohup, in OK/LOI từng cổng
bash scripts/vps/run.sh status
bash scripts/vps/run.sh stop           # dừng 6 service (và LiveKit nếu chính run.sh bật)
bash scripts/vps/run.sh build [auth]   # build lại 1 hoặc cả 6, không khởi động
```

Chạy từng service trong tmux (log hiện trực tiếp, `Ctrl+C` để dừng):

```bash
tmux new -s studyy -n auth
bash scripts/vps/run.sh auth           # Ctrl+b c để mở cửa sổ mới cho study, test, flashcard, group, meeting
```

Thứ tự: `auth` → `study` → `test` → `flashcard` → `group` → `meeting` (auth là cổng vào, meeting gọi sang group).
`start` không tạo thêm JVM nếu service đã `/health` 200, và **dừng với thông báo rõ** nếu một cổng đang bị
tiến trình khác chiếm mà không trả lời `/health`.

**JAR cũ:** `run.sh` ghi dấu hash mã nguồn khi tự build. Mã nguồn đổi sau đó thì lần `setup` kế tiếp build
lại, nhưng **nếu service đang chạy bản cũ thì chỉ cảnh báo** (thay JAR dưới chân JVM đang chạy có thể làm nó
lỗi): `run.sh stop && run.sh build && run.sh start`. JAR build tay hoặc bằng `deploy.sh` không có dấu nên được
giữ nguyên. Build bỏ qua test (`-DskipTests`). `mvnw` bị CRLF (do `git autocrlf` trên Windows) được tự đổi sang LF.

## Xem log truy cập

Tomcat ghi access log vào `/dev/shm/studyy-access` (RAM, không ghi đĩa; do `auth.extra.properties` cấu hình):

```bash
bash scripts/vps/run.sh log         # toàn bộ request
bash scripts/vps/run.sh log login   # chỉ /auth, /login, /register, password, /users
```

`Ctrl+C` để thoát. Chưa có request nào thì chờ tối đa 60 giây (đổi bằng `ACCESSLOG_WAIT`).

## Biến tuỳ chọn

| Biến | Mặc định |
| --- | --- |
| `REPO` | thư mục repo chứa script này |
| `ENVDIR` / `LOGDIR` / `RUNPID` | `scripts/vps/env` / `logs` / `pids` |
| `ACCESSLOG_DIR` | `/dev/shm/studyy-access` |
| `DB_HOST` `DB_PORT` `DB_NAME` `DB_USER` | `127.0.0.1` `5432` `studyy_dtb` `studyy_app` (chỉ khi **tạo** env mới) |
| `LIVEKIT_PUBLIC_URL` | `ws://<ip máy>:7880` (chỉ khi tạo env mới) |
| `LIVEKIT_VERSION` | `1.13.11` |
| `SKIP_LIVEKIT` / `OPEN_FIREWALL` / `STUDYY_SKIP_SETUP` | `0` / `1` / `0` |
| `START_TIMEOUT_SECONDS` | `60` mỗi service |

`.env` được nạp bằng `set -a; . file; set +a`, nên biến trong tệp thắng mặc định của `application.properties`;
`run.sh` ghi đè thêm `LOG_FILE` vào `LOGDIR`. Kiểm tra một `.env`:

```bash
bash -c 'set -a; . scripts/vps/env/auth.env; set +a; env | grep -E "^(DB_URL|SERVER_PORT)="'
```

## Chuyển từ systemd sang `run.sh`

```bash
systemctl stop studyy-auth studyy-study studyy-test studyy-flashcard studyy-group studyy-meeting
sudo bash scripts/vps/export-env.sh     # chép /opt/studyy*/.env về scripts/vps/env/
bash scripts/vps/run.sh start
```

Không tắt systemd thì hai bên tranh cổng `8081`–`8086` (`start` sẽ báo cổng bị chiếm). Quay lại:
`bash scripts/vps/run.sh stop && systemctl start studyy-auth studyy-study studyy-test studyy-flashcard studyy-group studyy-meeting`.

## Kiểm thử

```bash
bash scripts/vps/tests/run_test.sh   # giả lập Maven/Java/curl, không cần database hay mạng
```
