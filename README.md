<!-- Banner -->
<p align="center">
  <a href="https://www.uit.edu.vn/" title="Trường Đại học Công nghệ Thông tin">
    <img src="https://i.imgur.com/WmMnSRt.png" alt="Trường Đại học Công nghệ Thông tin | University of Information Technology">
  </a>
</p>

<h1 align="center"><b>PHÁT TRIỂN ỨNG DỤNG TRÊN THIẾT BỊ DI ĐỘNG</b></h1>

<h2 align="center">ỨNG DỤNG HỖ TRỢ HỌC TẬP NHÓM</h2>

<p align="center">
- Mã môn học: NT118<br>
- Mã lớp: NT118.R15<br>
- Năm học: HK1 (2026 - 2027)<br>
- Giảng viên: TS. Thái Huy Tân<br>
</p>




## Thành viên nhóm

| STT | MSSV | Họ và Tên | Chức vụ | Github | Email |
| ---: | :---: | --- | --- | --- | --- |
| 1 | 25521650 | Lê Minh Nhựt Tân | Lmao | [Acceleratorer](https://github.com/Acceleratorer) | 25521650@gm.uit.edu.vn |
| 2 | 25520097 | Phùng Thế Tuấn Anh | Thành viên | [bluek7041-code](https://github.com/bluek7041-code) | 25520097@gm.uit.edu.vn |
| 3 | 25521228 | Đoàn Đăng Nguyên | Nhóm trưởng | [FinnVnoi](https://github.com/FinnVnoi) | 25521228@gm.uit.edu.vn |
| 4 | 25520077 | Nguyễn Hữu Tuấn Anh | Thành viên | [RomeoDiTimJuliet](https://github.com/RomeoDiTimJuliet) | 25520077@gm.uit.edu.vn |



Đây là đặc tả cho một ứng dụng Android hỗ trợ học tập cá nhân và học tập theo nhóm. Người dùng có thể tạo tài khoản, quản lý các phiên học, học bằng flashcard, làm bài kiểm tra, tham gia nhóm, nhắn tin, gọi trực tiếp, quản lý lịch, tìm địa điểm học và theo dõi thống kê tiến độ.

Một luồng sử dụng tiêu biểu:

1. Người dùng đăng ký hoặc đăng nhập.
2. Người dùng bắt đầu một phiên học và theo dõi trạng thái học.
3. Người dùng tạo hoặc tham gia nhóm học.
4. Các thành viên trao đổi qua tin nhắn hoặc cuộc gọi.
5. Người dùng tạo flashcard, ôn tập, làm bài kiểm tra và xem tiến độ.
6. Người dùng quản lý lịch, nhận thông báo và xem thống kê học tập.

## Trạng thái repository

Toàn bộ hệ thống đã có source code và đang chạy thật trên VPS (`https://studxy-api.finnvnoi.top`):

| Hạng mục | Vị trí | Trạng thái |
| --- | --- | --- |
| Ứng dụng Android (Java + XML, View Binding) | [`app/StudyY`](app/StudyY) | Chạy được, gọi backend thật |
| Authentication + cổng vào + webadmin | [`backend/Authentication`](backend/Authentication/authentication_backend) | Đang chạy (cổng 8081) |
| Time (phiên học, lịch, mục tiêu, thống kê) | [`backend/Time`](backend/Time) | Đang chạy (8082) |
| Test (luyện đề) | [`backend/Test`](backend/Test/test_backend) | Đang chạy (8083) |
| Flashcard | [`backend/Flashcard`](backend/Flashcard/flashcard_backend) | Đang chạy (8084) |
| Meeting (phòng học trực tuyến, LiveKit) | [`backend/Meeting`](backend/Meeting/meeting_backend) | Đang chạy (8085) |
| Group (nhóm, tin nhắn, đẩy thông báo FCM) | [`backend/Group`](backend/Group/group_backend) | Đang chạy (8086) |
| Cấu trúc database | `backend/*/database/*.sql` | Chạy lại được trên PostgreSQL trống |
| Tài liệu API | [`docs/API.md`](docs/API.md) | Có |
| Roadmap | [PHASE.md](PHASE.md) | Có |

Các module Bản đồ, Đánh giá địa điểm **chưa được làm** (ngoài phạm vi bản nộp).

### Xác thực: đăng ký và quên mật khẩu dùng Google Authenticator (TOTP)

Backend không gửi SMS/email OTP. Khi đăng ký, hệ thống trả về một secret TOTP và URI `otpauth://`, ứng dụng hiển thị mã QR để thêm vào Google Authenticator. Tài khoản chỉ được kích hoạt sau khi người dùng nhập đúng mã 6 số (`POST /api/v1/auth/totp/confirm`), và hệ thống trả về 10 mã khôi phục dùng một lần.

Đăng nhập vẫn là số điện thoại + mật khẩu, không yêu cầu 2FA. Mã TOTP chỉ dùng cho đăng ký và quên mật khẩu. Mã khôi phục dùng thay mã TOTP khi mất điện thoại.

### Đăng nhập bằng Google (Flow A — ID token)

Backend nhận **Google ID token** tại `POST /api/v1/auth/oauth/google` và tự xác minh
chữ ký RS256 bằng bộ khóa công khai của Google (`GoogleTokenVerifier` +
`GoogleJwksProvider`, cache JWKS 1 giờ, tự nạp lại khi gặp `kid` lạ) nên **không cần
client secret** và không mở trình duyệt.

Chọn Flow A thay vì Flow B (authorization code + redirect) vì:

- Không phải giữ client secret trong app — thứ không thể bảo vệ được trong APK.
- Không cần Custom Tab/App Link, không phụ thuộc `redirect_uri`.
- Backend chỉ cần xác minh một JWT bằng JJWT đã có sẵn, không thêm dependency.

Phía app, ID token này do **Credential Manager** của Android cấp (thư viện
`androidx.credentials` + `googleid`), cấu hình bằng Web client ID.

Vì StudyY dùng **số điện thoại làm tên đăng nhập**, tài khoản Google mới phải trải
qua luồng 3 bước trước khi có phiên thật:

| Bước | Endpoint | Kết quả |
| --- | --- | --- |
| 1 | `POST /auth/oauth/google` | `session` nếu đã hoàn tất, ngược lại `linkToken` (15 phút) + `nextStep` |
| 2 | `POST /auth/oauth/google/phone` | Gắn số điện thoại, trả secret TOTP để vẽ QR |
| 2b | `POST /auth/oauth/google/phone/resume` | Người dùng thoát giữa lúc quét QR → lấy lại QR |
| 3 | `POST /auth/oauth/google/phone/confirm` | Kích hoạt tài khoản, trả session + 10 mã khôi phục |

Điểm thiết kế quan trọng:

- `linkToken` là JWT `type=phone_link` sống 15 phút, **không phải** access token.
  Khi `onboardingRequired = true` thì `session = null`, nên tài khoản chưa liên kết
  không thể gọi bất kỳ API cần xác thực nào.
- Cột `users.phone_number` cho phép `NULL` để chứa tài khoản Google trong lúc chờ
  liên kết; ràng buộc `chk_user_has_identity` bảo đảm mọi tài khoản luôn có ít nhất
  một định danh đăng nhập (`phone_number` hoặc `google_sub`).
- **Email không phải khóa duy nhất** và email Google **không** được tự động gộp vào
  tài khoản trùng email. Nếu gộp, kẻ kiểm soát một email Google sẽ chiếm được tài
  khoản số điện thoại của người khác.
- Tài khoản Google có `password_hash = NULL`; đăng nhập bằng mật khẩu trả `401`,
  còn `/auth/password/change` coi lần đặt đầu tiên là "đặt mật khẩu"
  (`currentPassword` được bỏ trống).

## Chạy backend

Yêu cầu: JDK 21 và PostgreSQL 16 (khi chạy profile `prod`). Chạy test không cần database vì profile `test` dùng H2 in-memory.

```bash
cd backend/Authentication/authentication_backend
./mvnw test                 # không cần PostgreSQL (xem số test ở báo cáo CI)
./mvnw spring-boot:run      # chạy local, profile dev
```

Cấu hình production nằm ở `src/main/resources/application-prod.properties`; mật khẩu database và JWT secret đọc từ biến môi trường (`STUDYY_DB_PASSWORD`, `STUDYY_JWT_SECRET`, ...). Không đặt `spring.profiles.active` trong file properties, hãy truyền qua biến môi trường.

### API chính

| Method | Đường dẫn | Mô tả |
| --- | --- | --- |
| POST | `/api/v1/auth/register` | Tạo tài khoản, trả về secret TOTP + URI QR |
| POST | `/api/v1/auth/totp/confirm` | Kích hoạt tài khoản, trả về 10 mã khôi phục |
| POST | `/api/v1/auth/totp/setup` | Cấp lại secret TOTP khi chưa kích hoạt |
| POST | `/api/v1/auth/login` | Đăng nhập, trả access token + refresh token |
| POST | `/api/v1/auth/refresh` | Cấp access token mới |
| POST | `/api/v1/auth/logout` | Thu hồi refresh token |
| GET | `/api/v1/auth/me` | Thông tin người dùng hiện tại |
| POST | `/api/v1/auth/password/forgot` | Bước 1 quên mật khẩu (luôn trả lời trung tính) |
| POST | `/api/v1/auth/password/reset` | Đặt lại mật khẩu bằng mã TOTP hoặc mã khôi phục |
| POST | `/api/v1/auth/password/change` | Đổi mật khẩu khi đã đăng nhập (hoặc đặt mật khẩu lần đầu) |
| POST | `/api/v1/auth/oauth/google` | Đăng nhập bằng Google ID token |
| POST | `/api/v1/auth/oauth/google/phone` | Liên kết số điện thoại cho tài khoản Google mới |
| POST | `/api/v1/auth/oauth/google/phone/resume` | Lấy lại mã QR TOTP khi thoát giữa lúc quét |
| POST | `/api/v1/auth/oauth/google/phone/confirm` | Kích hoạt tài khoản Google, cấp session + mã khôi phục |
| POST | `/api/v1/auth/passkeys/login/options` | Xin challenge đăng nhập bằng mã khóa (công khai) |
| POST | `/api/v1/auth/passkeys/login/finish` | Gửi chữ ký mã khóa, nhận session (công khai) |
| POST | `/api/v1/auth/passkeys/register/options` | Xin challenge tạo mã khóa (cần token) |
| POST | `/api/v1/auth/passkeys/register/finish` | Lưu mã khóa vừa tạo (cần token) |
| GET | `/api/v1/auth/passkeys` | Danh sách mã khóa của mình |
| DELETE | `/api/v1/auth/passkeys/{id}` | Xóa một mã khóa của mình |
| PUT | `/api/v1/users/me` | Sửa họ và tên |
| PUT | `/api/v1/users/me/phone` | Đổi số điện thoại (cần mã TOTP, thu hồi mọi phiên) |
| POST | `/api/v1/users/me/google` | Liên kết Google vào tài khoản hiện tại |
| PUT / DELETE | `/api/v1/users/me/avatar` | Đặt / xóa ảnh đại diện (body là byte ảnh, tối đa 2 MB) |
| GET | `/api/v1/users/{id}/avatar` | Xem ảnh đại diện của một người |
| DELETE | `/api/v1/users/me` | Xóa vĩnh viễn tài khoản của chính mình |
| GET | `/api/v1/health` | Kiểm tra API còn sống |

Mọi response dùng envelope `{success, message, data}`. Bảng trên chỉ là phần Authentication; phiên học, mục tiêu, lịch,
flashcard, bài kiểm tra, nhóm và phòng họp đều đi qua cùng base URL. Tài liệu đầy đủ từng tham số, lỗi và ví dụ
nằm ở [`docs/API.md`](docs/API.md).

## Trang quản trị (`/admin/`)

Backend phục vụ luôn giao diện quản trị tĩnh tại `https://studxy-api.finnvnoi.top/admin/`
(HTML/CSS/JavaScript thuần, không cần build frontend, không cần server riêng). Giao diện cho phép:

- **Tổng quan:** số liệu tài khoản, nội dung và học tập; biểu đồ đường (hoạt động 14 ngày), vành/tròn
  (thời gian học theo hoạt động, đề theo trạng thái, flashcard công khai/riêng tư, tiến độ học thẻ),
  cột (phân bố điểm) và bảng xếp hạng (đề, nhóm).
- **Người dùng:** tìm kiếm, lọc, sắp xếp, phân trang; khóa/mở khóa kèm lý do (tự đăng xuất mọi thiết bị);
  thu hồi phiên, đặt lại TOTP; xóa vĩnh viễn (nhập lại số điện thoại để xác nhận).
- **Flashcard / Đề kiểm tra / Nhóm:** thêm, sửa, xóa nội dung của **mọi** tác giả. Tác giả để trống thì hiển thị
  "StudyY Official". Nhập flashcard theo dòng `mặt trước|ảnh mặt trước|mặt sau|ảnh mặt sau` hoặc từ tệp
  `.txt/.md/.csv` (ảnh lấy từ URL, mọi định dạng, tự cắt vuông chính giữa); nhập câu hỏi từ
  `.csv/.tsv/.txt/.xlsx/.docx/.pdf`, xem trước và sửa/xóa đáp án trước khi lưu.
- **Nhật ký:** ai làm gì, lúc nào.

Tài khoản quản trị **không** nằm trong database mà đọc từ biến môi trường:

```bash
# /opt/studyy/.env
ADMIN_USERNAME=admin
ADMIN_PASSWORD=mat-khau-rat-dai        # hoặc hash BCrypt bắt đầu bằng $2
```

Nếu để trống, trang quản trị trả `503 Chưa cấu hình tài khoản quản trị`.
Admin token sống 8 giờ và tách hoàn toàn với token người dùng.

## Ứng dụng Android

Tài liệu dưới đây mô tả cách build app và nối vào backend. Cần JDK 21 (hoặc JBR của Android Studio) và Android SDK.

Mở thư mục `app/StudyY` bằng Android Studio, hoặc build bằng command line:

```powershell
cd app/StudyY
.\tools\build.ps1 -Tasks @('assembleDebug')
```

APK nằm ở `app/build/outputs/apk/debug/app-debug.apk`.

Địa chỉ backend mặc định là `https://studxy-api.finnvnoi.top/api/v1/`. Khi cần trỏ sang môi trường khác:

```powershell
.\tools\build.ps1 -Tasks @('assembleDebug') -GradleArgs @('-PstudyyApiBaseUrl=http://127.0.0.1:8081/api/v1/')
```

Đăng nhập Google dùng **Web client ID**, không phải Android client ID — có thể ghi đè khi build:

```powershell
.\tools\build.ps1 -Tasks @('assembleDebug') -GradleArgs @('-PstudyyGoogleWebClientId=xxx.apps.googleusercontent.com')
```

Phía Google Cloud Console cần:

1. OAuth consent screen đã cấu hình.
2. **Web application** client — dùng chung cho `GOOGLE_WEB_CLIENT_ID` ở backend và app.
3. **Android** client với package `com.doan.studyy` và SHA-1 của keystore dùng để ký
   APK (debug hoặc release). Thiếu SHA-1 đúng thì bảng chọn tài khoản sẽ báo lỗi
   `DEVELOPER_ERROR`.

Bản debug cho phép HTTP thường để trỏ vào backend chạy trên máy cục bộ; bản release chỉ dùng HTTPS.

Trên Windows, nếu Gradle báo `Unable to establish loopback connection`, đặt
`JAVA_TOOL_OPTIONS=-Djdk.net.unixdomain.tmpdir=C:/temp/afunix` (thư mục có sẵn, đường dẫn ngắn) rồi chạy lại.

### CI/CD và release APK

GitHub Actions chạy kiểm tra Android trên push/pull request và phát hành APK đã ký khi push tag dạng `v1.2.3`. Cách tạo secrets và release xem [`docs/android-ci-release.md`](docs/android-ci-release.md).

## Triển khai backend lên VPS

Hệ thống đang chạy tại `https://studxy-api.finnvnoi.top`. Caddy làm HTTPS (tự xin chứng chỉ Let's Encrypt) và chuyển tiếp vào Authentication ở `127.0.0.1:8081`; các service còn lại chỉ nghe nội bộ.

| Hạng mục | Giá trị |
| --- | --- |
| Thư mục cài đặt | `/opt/studyy` |
| Tiến trình | systemd: `studyy-auth`, `studyy-study`, `studyy-test`, `studyy-flashcard`, `studyy-meeting`, `studyy-group` |
| Cổng lắng nghe | Auth `8081`, Time `8082`, Test `8083`, Flashcard `8084`, Meeting `8085`, Group `8086` (chỉ nội bộ) |
| Cấu hình | `/opt/studyy/.env`, `/opt/studyy/config/application.properties` |
| JAR đang chạy | `/opt/studyy/app/current.jar` (symlink, giữ 3 bản gần nhất) |
| Sao lưu database | cron `/etc/cron.d/studyy-auth` |
| Định tuyến HTTPS | Caddy → `http://127.0.0.1:8081` (mẫu cấu hình: `backend/Authentication/authentication_backend/deploy/Caddyfile.studxy-api.conf`) |

Dựng từ một VPS trống chỉ với repo (cài Java/PostgreSQL/Caddy, import schema, build trên chính
VPS, tạo `.env`, cài systemd): xem [`docs/DEPLOY_VPS.md`](docs/DEPLOY_VPS.md).

Chạy thay systemd bằng tmux, dùng lại `.env` đang có: xem [`scripts/vps/README.md`](scripts/vps/README.md).

Nâng cấp phiên bản mới (script tự kiểm tra health check và rollback nếu lỗi):

```bash
scp target/demo-0.0.1-SNAPSHOT.jar root@<vps>:/root/studyy-auth-new.jar
ssh root@<vps> 'bash /opt/studyy/scripts/deploy.sh /root/studyy-auth-new.jar'
```

### Cấu hình Google Sign-In trên máy chủ

Phải có trong **cả** `/opt/studyy/.env` và `/opt/studyy/config/application.properties`:

```bash
GOOGLE_WEB_CLIENT_ID=130966022738-....apps.googleusercontent.com
# app.google.client-id=130966022738-....apps.googleusercontent.com
```

Thiếu biến này, `/auth/oauth/google` trả `503 Máy chủ chưa cấu hình đăng nhập Google`
trong khi các luồng đăng nhập khác vẫn hoạt động bình thường.

### Cấu hình đăng nhập bằng mã khóa (passkey)

Màn đăng nhập của app dùng nút "Đăng nhập bằng mã khóa" thay cho nút Google. Người dùng
tạo mã khóa trong **Hồ sơ → Mã khóa** sau khi đăng nhập bằng mật khẩu. Tính năng **tắt
(503)** cho đến khi cấu hình đủ:

1. Bảng `passkey_credentials` đã có sẵn trong `database/schema.sql`.
2. Đặt trong `.env` / `application.properties`: `PASSKEY_RP_ID` (domain bạn kiểm soát,
   không dùng IP hay `10.0.2.2`) và `PASSKEY_ORIGINS`, ví dụ
   `android:apk-key-hash:IDyoG8CCIYDva2aCpHK0vatgfmEsxErPxTMhA_AhFRc` (bản debug; bản release
   thêm origin theo SHA-256 chứng chỉ ký release).
3. Phục vụ `https://<PASSKEY_RP_ID>/.well-known/assetlinks.json` theo mẫu
   [`docs/passkeys-assetlinks.json`](docs/passkeys-assetlinks.json) (thêm SHA-256 của keystore release).
4. App không cần khai báo `rpId`: giá trị này nằm trong `options` do server trả về. Chỉ cần
   app gọi đúng backend (`studyyApiBaseUrl`) và chữ ký của APK khớp với `assetlinks.json`.

Kho challenge nằm trong bộ nhớ, chỉ đúng khi chạy một instance. Chi tiết ở
[`docs/API.md`](docs/API.md) mục 3.1.1.

### Khởi tạo database

Các script nằm trong `backend/*/database/`. Thứ tự và cách chạy trên PostgreSQL trống
được gói sẵn trong thư mục `Others/database` của bản nộp (`run_all.sh`). Chạy **bằng role
`studyy_app`, không phải `postgres`**, nếu không bảng sẽ thuộc `postgres` và ứng dụng nhận
`permission denied for table ...`:

```bash
psql -U studyy_app -d studyy_dtb -f backend/Authentication/authentication_backend/database/schema.sql
```

Mỗi service dùng một schema riêng trong cùng database `studyy_dtb`: `public` (Authentication),
`study` (Time, Flashcard), `test`, `grp` (Group).

Xem log và trạng thái:

```bash
systemctl status studyy-auth.service
journalctl -u studyy-auth.service -f
```

## Phạm vi chức năng

Bảng dưới là phạm vi đặc tả ban đầu. Mục "Trạng thái repository" ở trên cho biết phần nào đã làm.

| API / module | Mục đích | Chức năng chính |
| --- | --- | --- |
| `UserAPI` | Tài khoản và hồ sơ | Đăng ký bằng Google hoặc số điện thoại, đăng nhập, access/refresh token, xác thực TOTP, quên/đổi mật khẩu, hồ sơ, đăng xuất và xóa tài khoản |
| `StudySessionAPI` | Phiên học | Bắt đầu, tạm dừng, tiếp tục, kết thúc, khôi phục và đồng bộ phiên học; cập nhật trạng thái qua heartbeat |
| `FlashCardAPI` | Flashcard và ôn tập | Quản lý bộ thẻ, thẻ, thư mục; nhập dữ liệu; lưu bài dở dang; cập nhật tiến độ; tìm kiếm và sắp xếp |
| `TestAPI` | Bộ kiểm tra | Tạo và chỉnh sửa bộ kiểm tra; quản lý câu hỏi trắc nghiệm/tự luận; nộp bài; tổng hợp câu đúng/sai; xem lại hoặc làm lại bài |
| `GroupAPI` | Nhóm học tập/làm việc | Tạo nhóm, chọn loại nhóm, phân quyền, tham gia/rời nhóm, quản lý thành viên, blacklist và chia sẻ nhóm |
| `StudyActionAPI` | Hoạt động thành viên | Hiển thị trạng thái `STUDYING`, `PAUSED`, `OFFLINE` và thời gian học của thành viên trong nhóm |
| `ScheduleAPI` | Lịch và sự kiện | Nhập/xuất lịch `.ics`, tạo sự kiện có tên và thời gian, lặp theo các ngày được chọn hoặc các ngày tiếp theo, sửa/xóa sự kiện và hiển thị lịch hiện tại |
| `RoomCallingAPI` | Cuộc gọi trực tiếp | Signaling, tham gia/rời cuộc gọi, camera, micro, loa, chia sẻ màn hình, chất lượng mạng và trạng thái kết nối |
| `MessageAPI` | Tin nhắn nhóm | Gửi/lấy lịch sử, trả lời, sửa, thu hồi hoặc xóa mềm, đính kèm file/media và cập nhật realtime |
| `MapAPI` | Bản đồ và địa điểm | Hiển thị bản đồ, lấy vị trí, tìm địa điểm xung quanh, lưu/thích/xóa địa điểm và mở Google Maps để chỉ đường |
| `PlaceReviewAPI` | Đánh giá địa điểm | Xem đánh giá, chuyển sang Google Maps để đánh giá và tính điểm/phân loại từ đánh giá nội bộ |
| `StatisticAPI` | Thống kê | Thống kê thời gian phiên học; so sánh theo ngày và người dùng; thống kê thời gian, số lần ôn tập, tiến trình flashcard; thống kê thời gian, số câu đúng/sai và tỉ lệ đúng/sai của từng bộ kiểm tra |
| `NotifyAPI` | Thông báo và nhắc việc | Nhắc sự kiện từ lịch, thông báo tin nhắn, cuộc gọi và thay đổi hoạt động nhóm |

## Kiến trúc

```text
Android app (Java + XML, View Binding, MVVM)
        |  HTTPS / REST (OkHttp + Retrofit)
        v
Caddy (TLS) ---> Authentication :8081  (cổng vào duy nhất, kiểm tra JWT rồi chuyển tiếp)
                     |-- Time       :8082   phiên học, lịch, mục tiêu, thống kê
                     |-- Test       :8083   luyện đề
                     |-- Flashcard  :8084   flashcard
                     |-- Meeting    :8085   cấp token phòng họp
                     `-- Group      :8086   nhóm, tin nhắn, thiết bị nhận thông báo
                              |
PostgreSQL 16 (database studyy_dtb, mỗi service một schema)

Dịch vụ ngoài: Google Identity (đăng nhập), Firebase Cloud Messaging (đẩy thông báo),
               LiveKit (SFU cho phòng họp, WebRTC)
```

Tin nhắn nhóm dùng polling 3 giây khi màn hình hiển thị (không dùng WebSocket).

## Phần mềm và dịch vụ sử dụng

| Thành phần | Công nghệ / dịch vụ |
| --- | --- |
| Ứng dụng Android | Android Studio, Java 11 + XML, View Binding, Navigation Component, Material Components, Room (SQLite cục bộ) |
| Gọi API | OkHttp, Retrofit 2, Gson |
| Xác thực | Mật khẩu + TOTP (RFC 6238), Google Sign-In (Credential Manager), passkey (WebAuthn) |
| Backend | Java 21, Spring Boot, Spring Security, JWT (JJWT), Spring Data JPA / JdbcTemplate |
| Cơ sở dữ liệu | PostgreSQL 16 (backend); H2 chỉ dùng cho test |
| Phòng họp trực tuyến | LiveKit (WebRTC SFU, tự host trên VPS) + `livekit-android` |
| Thông báo | Firebase Cloud Messaging |
| Biểu đồ trong app | MPAndroidChart |
| Nhập tệp trong app/webadmin | Apache POI (xlsx), PDFBox (pdf), đọc CSV/TXT |
| Triển khai | VPS Ubuntu, systemd, Caddy (HTTPS), script `deploy.sh` có health-check và rollback |
| Kiểm thử | JUnit, MockMvc, MockWebServer, Postman/newman |
| CI | GitHub Actions (Maven, Android) |

## Định dạng dữ liệu flashcard

Theo đặc tả:

- Người dùng có thể tự nhập flashcard.
- Với `.txt` hoặc `.md`, mặt trước và mặt sau được tách bằng dấu `-` hoặc `|`.
- Với `.csv` hoặc `.xlsx`, dữ liệu được đọc theo cột.

### File đặc tả

File `Dac-ta-do-an.xlsx` là nguồn đặc tả chức năng. Trong webadmin có thể nhập flashcard theo dạng `mặt trước|ảnh|mặt sau|ảnh`.

## Cấu trúc repository

```text
.
├── app/StudyY/                # Ứng dụng Android (Android Studio / Gradle)
├── backend/
│   ├── Authentication/        # Auth + cổng vào + webadmin (:8081)
│   ├── Time/                  # Phiên học, lịch, thống kê (:8082)
│   ├── Test/                  # Luyện đề (:8083)
│   ├── Flashcard/             # Flashcard (:8084)
│   ├── Meeting/               # Phòng họp LiveKit (:8085)
│   └── Group/                 # Nhóm, tin nhắn, FCM (:8086)
├── docs/                      # API.md, đặc tả chức năng, báo cáo
├── .github/workflows/         # CI Maven + Android, release APK
├── Dac-ta-do-an.xlsx          # File đặc tả chức năng
├── PHASE.md                   # Roadmap
└── README.md                  # Tổng quan dự án
```
