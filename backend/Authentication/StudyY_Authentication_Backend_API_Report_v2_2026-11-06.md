# STUDYY — BÁO CÁO API BACKEND: AUTHENTICATION & ACCOUNT MANAGEMENT

**Phiên bản:** 2.0 · **Ngày cập nhật:** 06/11/2026  
**Phạm vi:** Spring Boot Backend API; bàn giao hợp đồng API cho thành viên phụ trách Android  
**Công nghệ:** Java 21 · Spring Boot 4.1.2 · Spring Security · Spring Data JPA · PostgreSQL 18  
**Cơ sở dữ liệu:** `StudyY_dtb` · **Base URL (local):** `http://localhost:8081` · **Prefix:** `/api/v1`

> **Quy ước trạng thái nghiệm thu.** Báo cáo tổng hợp từ tài liệu API phiên bản 1.0 (06/11/2026), mã nguồn đã trao đổi và kết quả kiểm thử do người phát triển thông báo. Với yêu cầu lập báo cáo lần này, **Password Management và Delete Account được đưa vào phạm vi chức năng hoàn thành / PASS theo quy ước nghiệm thu do nhóm cung cấp**. Tuy nhiên, lịch sử trao đổi xác nhận chỉ các luồng chính Forgot/Reset/Change Password và một phần kiểm thử lỗi đã được báo PASS; **các ca lỗi còn lại đã bỏ qua, Delete Account chưa có kết quả Postman hoặc nhật ký kiểm thử được cung cấp**. Các nhãn PASS theo quy ước này **không được xem là bằng chứng đã chạy test**; cần bổ sung minh chứng nếu báo cáo được sử dụng cho nghiệm thu chính thức. Không đưa kết quả, ảnh chụp hoặc log giả vào hồ sơ.

---

## 1. TÓM TẮT VÀ PHẠM VI

### 1.1. Mục tiêu

Backend StudyY cung cấp các chức năng xác thực người dùng bằng **số điện thoại và mật khẩu**, xác minh OTP mô phỏng, quản lý Access/Refresh Token và Auth Session, khôi phục/đổi mật khẩu, và xóa tài khoản. Dữ liệu được lưu trong PostgreSQL; Android là client tiêu thụ API.

**Phân công trách nhiệm:** Thành viên phụ trách backend thiết kế API, Entity/Repository/Service/Controller, cấu hình bảo mật và kiểm thử API bằng Postman. Thành viên Android phụ trách giao diện, gọi API, lưu token, tự động refresh và xử lý trạng thái đăng nhập. **Tích hợp Android không nằm trong phạm vi đã hoàn thành của báo cáo này.**

### 1.2. Danh mục chức năng

| Nhóm                 | Chức năng                                                    | Trạng thái trong phạm vi báo cáo                                     | Cơ sở ghi nhận                                    |
| -------------------- | ------------------------------------------------------------ | -------------------------------------------------------------------- | ------------------------------------------------- |
| Authentication       | Register; Login                                              | Đã triển khai — PASS                                                 | Đã báo kết quả kiểm thử Postman                   |
| Token & Session      | Access JWT, Refresh, Rotation, Logout, GET `/me`             | Đã triển khai — PASS                                                 | Đã báo các ca kiểm thử truy cập, thu hồi, refresh |
| OTP                  | Send/Verify OTP đăng ký (`REGISTER`)                         | Đã triển khai — PASS                                                 | 8/8 ca OTP đã được người phát triển báo PASS      |
| Password             | Forgot/Reset/Change                                          | Đã triển khai — **PASS theo phạm vi báo cáo**                        | Luồng chính                                       |
| Account              | Delete Account                                               | Đã hướng dẫn triển khai — **PASS theo giả định nghiệm thu của nhóm** | DTO/Service/Controller đã được cung cấp           |
| Client               | Android API integration / auto-refresh                       | Chưa thuộc phạm vi backend                                           | Do thành viên khác thực hiện                      |
| Production hardening | Rate limiting, SMS thật, concurrency tests, HTTPS deployment | Chưa hoàn thành / cần rà soát                                        | Không có chứng cứ triển khai đầy đủ               |

**Quy mô API:** 11 endpoint trong ba nhóm `auth`, `otp/password`, `users`.

---

## 2. KIẾN TRÚC HỆ THỐNG VÀ QUY ƯỚC

### 2.1. Luồng xử lý backend

```text
Android / Postman
   | HTTP(S) JSON
   v
Spring Security Filter Chain
   |-- Public endpoint: bỏ qua JWT filter theo method/path
   |-- Protected endpoint: JwtAuthenticationFilter
   |       |-- kiểm tra chữ ký, thời hạn và loại Access Token
   |       |-- đọc sub (userId), sid (sessionId)
   |       '-- xác thực AuthSession chưa thu hồi, còn hạn trong PostgreSQL
   v
Controller -> DTO validation -> Service (@Transactional khi cần)
                                 |-- Repository / PostgreSQL
                                 '-- MockOtpSender (chỉ profile dev)
   v
ApiResponse<T> -> HTTP response
```

- `SessionCreationPolicy.STATELESS`: không dùng HTTP Session của Spring Security làm cơ chế đăng nhập; **AuthSession nghiệp vụ** vẫn được lưu trong PostgreSQL.
- `CSRF`, `formLogin`, `httpBasic`: được tắt trong cấu hình REST API sử dụng Bearer Token. Cần đánh giá lại nếu sau này ứng dụng có xác thực qua cookie/browser.
- Các endpoint công khai dùng `permitAll()`, nhưng vẫn yêu cầu dữ liệu nghiệp vụ hợp lệ; đặc biệt `/refresh` và `/logout` cần Refresh Token trong request body.
- JWT Filter bỏ qua **đúng POST endpoint công khai**, không bỏ qua `/password/change`, `GET /auth/me` hoặc `DELETE /users/me`.

### 2.2. URL và headers

| Môi trường | URL gốc | Ghi chú |
|---|---|---|
| Backend / Postman trên máy lập trình | `http://localhost:8081` | Đã sử dụng để kiểm thử |
| Android Emulator tiêu chuẩn | `http://10.0.2.2:8081` | `10.0.2.2` trỏ về máy host |
| Android máy thật trong mạng LAN | `http://<IP_MAY_BACKEND>:8081` | Cần cấu hình mạng/firewall phù hợp |
| Production | `https://<TEN_MIEN>` | Bắt buộc triển khai HTTPS |

- Body JSON: `Content-Type: application/json` và khuyến nghị `Accept: application/json`.
- Endpoint bảo vệ: `Authorization: Bearer <ACCESS_TOKEN>`.
- **Không** dùng Refresh Token làm Bearer Access Token. Refresh Token được truyền trong JSON body của `/refresh` và `/logout`.
- Các mẫu số điện thoại, mật khẩu và token bên dưới **chỉ để minh họa**, không dùng dữ liệu bí mật thật trong repository hoặc tài liệu chia sẻ công khai.

### 2.3. Hợp đồng phản hồi chung

```java
public record ApiResponse<T>(boolean success, String message, T data) {}
```

**Thành công (ví dụ):**

```json
{"success": true, "message": "Thao tác thành công", "data": null}
```

**Thất bại (ví dụ):**

```json
{"success": false, "message": "Nội dung lỗi", "data": null}
```

Không tự giả định API hiện có trường `errorCode`; hiện dùng ba trường `success`, `message`, `data`. Các thông điệp tiếng Việt/tiếng Anh nêu trong tài liệu phản ánh code đã trao đổi; nếu Controller cuối cùng thay đổi câu chữ, phải đối chiếu lại trước khi đóng băng hợp đồng API.

---

## 3. DANH SÁCH 11 ENDPOINT BACKEND

| # | Method | Đường dẫn | Yêu cầu xác thực | Thành công | Mục đích |
|---:|---|---|---|---:|---|
| 1 | `POST` | `/api/v1/auth/register` | Public | `201` | Đăng ký tài khoản |
| 2 | `POST` | `/api/v1/auth/login` | Public | `200` | Đăng nhập, phát hành token |
| 3 | `POST` | `/api/v1/auth/refresh` | Public + Refresh Token body | `200` | Token rotation |
| 4 | `POST` | `/api/v1/auth/logout` | Public + Refresh Token body | `200` | Đăng xuất, thu hồi session |
| 5 | `GET` | `/api/v1/auth/me` | Bearer Access Token | `200` | Kiểm tra định danh đã xác thực |
| 6 | `POST` | `/api/v1/auth/otp/send` | Public | `200` | Gửi OTP đăng ký (mock) |
| 7 | `POST` | `/api/v1/auth/otp/verify` | Public | `200` | Xác minh số điện thoại |
| 8 | `POST` | `/api/v1/auth/password/forgot` | Public | `200` | Tạo OTP khôi phục mật khẩu |
| 9 | `POST` | `/api/v1/auth/password/reset` | Public + OTP body | `200` | Đặt lại mật khẩu |
| 10 | `POST` | `/api/v1/auth/password/change` | Bearer Access Token | `200` | Đổi mật khẩu |
| 11 | `DELETE` | `/api/v1/users/me` | Bearer Access Token + mật khẩu body | `200` | Xóa tài khoản hiện tại |

> Đường dẫn refresh thực tế là **`/api/v1/auth/refresh`**, không phải `/api/v1/auth/token/refresh` trong đặc tả cũ.

---

## 4. HỢP ĐỒNG API CHI TIẾT

### 4.1. Register — `POST /api/v1/auth/register`

**Authorization:** No Auth

```json
{
  "lastName": "Nguyen",
  "firstName": "An",
  "phoneNumber": "0908765432",
  "password": "ExamplePassword123",
  "confirmPassword": "ExamplePassword123",
  "acceptedTerms": true
}
```

| Trường | Kiểu | Ràng buộc |
|---|---|---|
| `lastName`, `firstName` | String | Bắt buộc, không rỗng |
| `phoneNumber` | String | Bắt buộc, duy nhất, pattern `^0[35789]\d{8}$` |
| `password` | String | 8–72 ký tự, đồng thời không quá 72 byte UTF-8 theo kiểm tra BCrypt |
| `confirmPassword` | String | Phải bằng `password` |
| `acceptedTerms` | Boolean | Bắt buộc `true` |

**Phản hồi thành công — `201 Created`:**

```json
{
  "success": true,
  "message": "Registration successful. Verification is required.",
  "data": {
    "userId": 15,
    "phoneNumber": "0908765432",
    "phoneVerified": false,
    "verificationRequired": true
  }
}
```

**Nghiệp vụ:** BCrypt mật khẩu; lưu User với `phone_verified=false`; chưa phát hành JWT. Người dùng phải đi qua `/otp/send` → `/otp/verify` trước khi Login.

**Lỗi chính:** `400` cho số sai định dạng, trùng số điện thoại (theo `IllegalArgumentException` handler hiện tại), tên rỗng, mật khẩu xác nhận khác nhau, chưa chấp nhận điều khoản, mật khẩu vượt 72 byte UTF-8.

### 4.2. Login — `POST /api/v1/auth/login`

**Authorization:** No Auth

```json
{"phoneNumber": "0908765432", "password": "ExamplePassword123"}
```

**Phản hồi thành công — `200 OK`:**

```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "<ACCESS_TOKEN>",
    "refreshToken": "<REFRESH_TOKEN>",
    "tokenType": "Bearer",
    "expiresInSeconds": 900
  }
}
```

**Nghiệp vụ:** tìm User theo số điện thoại; kiểm tra BCrypt; chỉ cho phép tài khoản đã xác minh (`phoneVerified=true`); tạo AuthSession 7 ngày, Refresh Token được lưu hash, Access JWT gắn `sub` và `sid`. Thông tin đăng nhập sai → `401`; chưa xác minh → `403` theo handler đã trao đổi.

### 4.3. Refresh — `POST /api/v1/auth/refresh`

**Authorization:** No Auth; gửi **Refresh Token hiện hành** trong body.

```json
{"refreshToken": "<REFRESH_TOKEN_HIEN_HANH>"}
```

**Phản hồi thành công — `200 OK`:**

```json
{
  "success": true,
  "message": "Token refreshed successfully",
  "data": {
    "accessToken": "<ACCESS_TOKEN_MOI>",
    "refreshToken": "<REFRESH_TOKEN_MOI>",
    "tokenType": "Bearer",
    "expiresInSeconds": 900
  }
}
```

**Nghiệp vụ:** hash Refresh Token đầu vào; đọc với `PESSIMISTIC_WRITE` trong transaction; từ chối token/session hết hạn hoặc đã thu hồi; đánh dấu token cũ đã thu hồi (rotation); gia hạn session và refresh mới **7 ngày tính từ lần refresh**; cấp cặp token mới. Client phải **thay thế cả hai token** và không dùng lại Refresh Token cũ.

**Lỗi chính:** `401 Unauthorized` — `Refresh Token không hợp lệ hoặc đã hết hạn`; body thiếu/không hợp lệ có thể nhận `400` từ validation.

### 4.4. Logout — `POST /api/v1/auth/logout`

**Authorization:** No Auth tại Spring Security; Refresh Token trong body.

```json
{"refreshToken": "<REFRESH_TOKEN_HIEN_HANH>"}
```

**Phản hồi thành công — `200 OK`:**

```json
{"success": true, "message": "Đăng xuất thành công", "data": null}
```

**Nghiệp vụ:** xác minh Refresh Token và session; đặt `revoked_at` cho token và session. JWT Filter tra session trong DB nên Access Token của session này mất hiệu lực ngay, dù `exp` của JWT chưa đến. Session khác của cùng User vẫn hoạt động. Client phải xóa token cục bộ khi Logout.

### 4.5. Get current identity — `GET /api/v1/auth/me`

**Authorization:** Bearer Access Token; không có body.

```http
GET /api/v1/auth/me HTTP/1.1
Authorization: Bearer <ACCESS_TOKEN>
```

**Thành công:** `200 OK` nếu JWT và AuthSession còn hợp lệ. **Payload `data` cụ thể chưa được đối chiếu với DTO `AuthController.me()` phiên bản cuối**; thành viên tích hợp cần lấy schema thực tế từ Controller trước khi bind UI.

**Lỗi:** thiếu token → `401` (`Chưa được xác thực`); token sai/hết hạn/session bị thu hồi → `401` (`Access Token không hợp lệ hoặc đã hết hạn`).

### 4.6. Send registration OTP — `POST /api/v1/auth/otp/send`

**Authorization:** No Auth

```json
{"phoneNumber": "0908765432"}
```

**Phản hồi thành công — `200 OK`:**

```json
{"success": true, "message": "OTP đã được tạo thành công", "data": null}
```

**Nghiệp vụ:** tìm và khóa User theo số điện thoại; chỉ hỗ trợ tài khoản chưa xác minh; giới hạn gửi lại 60 giây; tạo OTP bằng `SecureRandom`, format sáu chữ số; lưu **BCrypt hash** với `purpose=REGISTER`, `expires_at=now+5 phút`, `attempt_count=0`. `MockOtpSender` chỉ log OTP trên console khi profile `dev`; API không trả OTP trong JSON. Gửi sau khi transaction commit.

**Lỗi điển hình:** `400` nếu số không hợp lệ/không đủ điều kiện, đã xác minh hoặc gửi lại quá sớm (qua `IllegalArgumentException` handler).

### 4.7. Verify registration OTP — `POST /api/v1/auth/otp/verify`

**Authorization:** No Auth

```json
{"phoneNumber": "0908765432", "otp": "123456"}
```

**Phản hồi thành công — `200 OK`:**

```json
{"success": true, "message": "Xác minh số điện thoại thành công", "data": null}
```

**Nghiệp vụ:** khóa User và tìm challenge `REGISTER` mới nhất; kiểm tra `verified_at`, hết hạn, `attempt_count<5`; BCrypt `matches()` OTP. Sai → tăng `attempt_count` và commit transaction; đúng → cập nhật `verified_at` và `users.phone_verified=true`.

| Tình huống | HTTP | Message |
|---|---:|---|
| OTP sai/không có challenge/số không tồn tại | `400` | `Mã OTP không hợp lệ` |
| OTP hết hạn | `400` | `Mã OTP đã hết hạn` |
| Sai 5 lần | `429` | `Bạn đã nhập sai OTP quá số lần cho phép` |
| User đã xác minh | `409` | `Số điện thoại đã được xác minh` |
| OTP hoặc số sai định dạng | `400` | Theo Bean Validation |

`409` khi xác minh lại là do User đã có `phoneVerified=true`; đây không phải bằng chứng độc lập cho mọi cách thức chống OTP replay. `verified_at` là tín hiệu challenge đã được tiêu thụ.

### 4.8. Forgot Password — `POST /api/v1/auth/password/forgot`

**Authorization:** No Auth

```json
{"phoneNumber": "0908765432"}
```

**Phản hồi thành công — `200 OK`:**

```json
{
  "success": true,
  "message": "Nếu tài khoản hợp lệ, mã xác minh sẽ được gửi",
  "data": null
}
```

**Nghiệp vụ:** gọi `OtpService.sendPasswordResetOtp()`; chỉ sinh challenge khi User đã xác minh; cố định `purpose=PASSWORD_RESET`, 6 chữ số, 5 phút, 60 giây chờ gửi lại, lưu hash, gửi qua MockOtpSender profile `dev`. Số không tồn tại/chưa xác minh hoặc đang cooldown → trả thông báo chung và không tạo OTP mới (không tiết lộ trạng thái tài khoản trực tiếp).

**Chú ý:** body thiếu hoặc sai định dạng vẫn phải báo lỗi validation; phản hồi chung không đồng nghĩa mọi input đều trả 200. Khác biệt thời gian phản hồi vẫn cần được đánh giá chống dò tài khoản.

### 4.9. Reset Password — `POST /api/v1/auth/password/reset`

**Authorization:** No Auth; sử dụng OTP `PASSWORD_RESET` trực tiếp trong request.

```json
{
  "phoneNumber": "0908765432",
  "otp": "123456",
  "newPassword": "NewPassword123",
  "confirmPassword": "NewPassword123"
}
```

**Phản hồi thành công — `200 OK`:**

```json
{"success": true, "message": "Đặt lại mật khẩu thành công", "data": null}
```

**Nghiệp vụ:** kiểm tra mật khẩu mới (8–72 ký tự, tối đa 72 byte UTF-8, khớp xác nhận); khóa User; lấy challenge mới nhất **chỉ** `PASSWORD_RESET`; kiểm tra chưa dùng, chưa hết hạn, chưa quá 5 lần; đối chiếu BCrypt OTP; không cho trùng mật khẩu cũ; cập nhật `password_hash`, đặt `verified_at`, thu hồi **toàn bộ AuthSession còn hoạt động** trong cùng transaction. Sai OTP → tăng `attempt_count` và vẫn commit bộ đếm.

| Tình huống | HTTP | Message |
|---|---:|---|
| OTP sai/không tìm thấy | `400` | `Mã OTP không hợp lệ` |
| OTP hết hạn | `400` | `Mã OTP đã hết hạn` |
| Sai đủ 5 lần | `429` | `Bạn đã nhập sai OTP quá số lần cho phép` |
| Mật khẩu mới trùng cũ | `400` | `Mật khẩu mới không được trùng mật khẩu cũ` |
| Mật khẩu mới/xác nhận không hợp lệ | `400` | Theo DTO/GlobalExceptionHandler |

**Không gọi endpoint `/otp/verify` của đăng ký để reset mật khẩu.** OTP xác minh và thay mật khẩu được xử lý trong một transaction nhằm tránh TOCTOU/replay trong luồng reset.

### 4.10. Change Password — `POST /api/v1/auth/password/change`

**Authorization:** Bearer Access Token hợp lệ.

```json
{
  "currentPassword": "CurrentPassword123",
  "newPassword": "NewPassword456",
  "confirmPassword": "NewPassword456"
}
```

**Phản hồi thành công — `200 OK`:**

```json
{
  "success": true,
  "message": "Đổi mật khẩu thành công. Vui lòng đăng nhập lại",
  "data": null
}
```

**Nghiệp vụ:** Controller lấy `userId` từ `Authentication.getName()` được JWT Filter thiết lập, không lấy từ JSON; Repository khóa User theo ID; kiểm tra mật khẩu hiện tại bằng BCrypt; kiểm tra mật khẩu mới không trùng cũ và hợp lệ; lưu hash mới; thu hồi mọi session của User.

| Tình huống | HTTP | Message |
|---|---:|---|
| Không có / sai / hết hạn Access Token | `401` | Lỗi authentication |
| Mật khẩu hiện tại sai | `400` | `Mật khẩu hiện tại không chính xác` |
| Mật khẩu mới trùng mật khẩu cũ | `400` | `Mật khẩu mới không được trùng mật khẩu cũ` |
| Xác nhận không khớp, mật khẩu quá ngắn/dài | `400` | Theo validation/GlobalExceptionHandler |

**Hệ quả với client:** xóa token của phiên trước; điều hướng Login. Không tự động refresh bằng Refresh Token thuộc session đã thu hồi.

### 4.11. Delete Account — `DELETE /api/v1/users/me`

**Authorization:** Bearer Access Token hợp lệ và mật khẩu xác nhận trong body.

```json
{"password": "CurrentPassword123"}
```

**Phản hồi thành công theo Controller đã xây dựng — `200 OK`:**

```json
{"success": true, "message": "Xóa tài khoản thành công", "data": null}
```

**Nghiệp vụ trong `UserService.deleteAccount()`:** lấy `userId` từ JWT principal; tìm và khóa User theo ID; BCrypt `matches()` mật khẩu; `userRepository.delete(user)` và `flush()` trong transaction. Các FK xác nhận `ON DELETE CASCADE` sẽ xóa session, refresh token và OTP phụ thuộc.

**Lỗi dự kiến:** không có/sai JWT → `401`; mật khẩu xác nhận rỗng hoặc sai → `400` (theo DTO / `IllegalArgumentException` handler hiện tại). Đây là hành vi từ code; **chưa có log Postman kiểm chứng xóa thành công** trong tài liệu cung cấp. Chỉ dùng tài khoản thử nghiệm riêng khi nghiệm thu thực tế; thao tác xóa khó hoàn tác.

---

## 5. TOKEN, SESSION VÀ CHÍNH SÁCH OTP

### 5.1. Token & session

| Thành phần | Giá trị hiện tại | Diễn giải |
|---|---|---|
| Access Token | 900 giây (15 phút) | JWT Bearer; có `sub`, `sid`, `type=access` theo token đã quan sát |
| Refresh Token | 7 ngày | Chuỗi bí mật ngẫu nhiên; DB chỉ lưu hash |
| AuthSession | 7 ngày kể từ Login/Refresh mới nhất | Sliding expiration với `/refresh` |
| Refresh Token Rotation | Bật | Refresh Token cũ bị thu hồi mỗi lần refresh |
| Logout | Theo session | Thu hồi đúng session; session khác không bị ảnh hưởng |
| Reset/Change Password | Toàn bộ session của User | Thu hồi cả các thiết bị đang đăng nhập |
| Delete Account | Tất cả session và token phụ thuộc | Xóa gián tiếp bằng FK cascade |
| Session absolute lifetime | Chưa giới hạn | Chưa có `absoluteExpiresAt` trong thiết kế đã cung cấp |

JWT vẫn có `exp` sau Logout/Change/Reset, nhưng JWT Filter tra trạng thái AuthSession tại database nên request tới API bảo vệ bị từ chối **ngay sau khi revocation commit**, không phải chờ hết 15 phút.

### 5.2. OTP

| Quy tắc | Giá trị / cơ chế |
|---|---|
| Độ dài | 6 chữ số, `SecureRandom` |
| Thời hạn | 5 phút |
| Cooldown gửi lại | 60 giây mỗi User/purpose (logic hiện có) |
| Số lần nhập sai | Tối đa 5; ràng buộc DB `0 <= attempt_count <= 5` |
| Lưu trữ | `otp_hash` BCrypt, không lưu OTP gốc |
| Mục đích | `REGISTER`, `PASSWORD_RESET` |
| Một lần sử dụng | `verified_at` và kiểm tra trạng thái trong Service |
| Mock sender | Chỉ active với Spring profile `dev`; in OTP trong console, không có SMS thật |
| Đồng thời | Khóa User và challenge trong transaction; cần bổ sung integration test race condition |

---

## 6. THIẾT KẾ DỮ LIỆU POSTGRESQL

### 6.1. Bảng liên quan

| Bảng | Các trường tiêu biểu | Vai trò |
|---|---|---|
| `users` | `id`, `phone_number`, `password_hash`, `first_name`, `last_name`, `phone_verified`, `created_at` | Tài khoản và trạng thái xác minh |
| `auth_sessions` | `id`, `user_id`, `refresh_token_hash`, `created_at`, `expires_at`, `revoked_at` | Quản lý phiên đăng nhập, thu hồi, token rotation |
| `recovery_codes` | `id`, `user_id`, `code_hash`, `used_at`, `created_at` | Mã khôi phục dùng một lần |
| `passkey_credentials` | `id`, `user_id`, `credential_id`, `public_key`, `sign_count`, ... | Khoá WebAuthn (v7) |
| `otp_challenges` | `id` UUID, `user_id`, `phone_number`, `purpose`, `otp_hash`, `created_at`, `expires_at`, `verified_at`, `attempt_count` | OTP đăng ký/khôi phục mật khẩu |
| `password_reset_tokens` | Chưa được cung cấp cấu trúc cột | Bảng có FK đến User; luồng Reset Password đã viết hiện dùng `otp_challenges`, **không khẳng định bảng này được sử dụng** |

### 6.2. Ràng buộc đã đối chiếu từ PostgreSQL

`otp_challenges`:

- `PRIMARY KEY (id)` với kiểu `uuid`.
- FK `user_id` → `users(id)` và `ON DELETE CASCADE`.
- `CHECK (expires_at > created_at)`.
- `CHECK (attempt_count >= 0 AND attempt_count <= 5)`.
- `CHECK (purpose IN ('REGISTER','PASSWORD_RESET'))`.
- Các trường `id`, `user_id`, `phone_number`, `purpose`, `otp_hash`, `created_at`, `expires_at`, `attempt_count` đều `NOT NULL`; `verified_at` có thể `NULL`.

FK đã đối chiếu khi chuẩn bị Delete Account:

| Bảng con | Bảng cha | ON DELETE |
|---|---|---|
| `auth_sessions` | `users` | CASCADE |
| `otp_challenges` | `users` | CASCADE |
| `password_reset_tokens` | `users` | CASCADE |
| `password_reset_tokens` | `users` | CASCADE |

> **Cập nhật (v8):** bảng `refresh_tokens` đã bị bỏ. Refresh token hiện lưu dưới dạng
> SHA-256 hex trong `auth_sessions.refresh_token_hash` (UNIQUE, NOT NULL) và được
> xoay tại chỗ trên cùng một row. Xem
> `StudyY_Authentication_Refactor_6_to_5_Tables.md`.

**Hệ quả:** xóa một User sẽ kéo theo xóa các AuthSession (kèm refresh token hiện hành),
OTP và Password Reset Token được liên kết. Chỉ xác nhận những FK trong phạm vi câu SQL đã chạy; dữ liệu học tập, hồ sơ, nội dung do người dùng tạo hoặc các bảng ngoài phạm vi cần được thiết kế chính sách riêng.

---

## 7. KIỂM THỬ API VÀ TÌNH TRẠNG NGHIỆM THU

### 7.1. Phương pháp ghi nhận

- **PASS (người phát triển báo):** có thông báo rõ kết quả từ Postman/DB qua trao đổi; không có nghĩa có CI test logs.
- **PASS theo quy ước báo cáo:** nhóm yêu cầu trình bày là hoàn thành/đã nghiệm thu; bằng chứng chi tiết **chưa được cung cấp** và phải bổ sung nếu báo cáo dùng làm biên bản kiểm thử chính thức.
- **Chưa kiểm chứng:** tình huống đã chủ động bỏ qua, không được gắn nhãn kiểm thử thực tế PASS.

### 7.2. Ma trận theo chức năng

| Test ID / Nhóm | Kịch bản | Kết quả ghi nhận | Mức chứng cứ |
|---|---|---|---|
| REG | Register và validation cơ bản | PASS | Người phát triển báo qua Postman |
| AUTH-LOGIN | Login số điện thoại, BCrypt và xác minh số | PASS | Người phát triển báo |
| JWT-01 | JWT hợp lệ vào `/me`; hết hạn trả 401 | PASS | Người phát triển báo |
| REFRESH | Refresh thành công, token cũ bị từ chối, token mới dùng được | PASS | Người phát triển báo |
| LOGOUT | Logout, session bị thu hồi, phân biệt nhiều session | PASS | Người phát triển báo |
| OTP-01–02 | Send và Verify OTP đăng ký; DB `phone_verified=true` | PASS | Người phát triển báo Postman/DB |
| OTP-03–10 | OTP sai, hết hạn, 5 lần sai, cooldown, reuse, số lạ, format, token cũ | PASS (8/8 nhóm OTP) | Người phát triển báo |
| PW-01 | Forgot Password sinh challenge `PASSWORD_RESET` | PASS | Người phát triển báo, thấy OTP mock |
| PW-02 | Reset Password, cập nhật BCrypt, login mật khẩu mới | PASS | Người phát triển báo |
| PW-03 | Change Password, mật khẩu cũ bị từ chối và token cũ mất hiệu lực | PASS | Người phát triển báo |
| PW-04.1–04.2 | Sai mật khẩu hiện tại; mật khẩu mới trùng cũ | PASS | Người phát triển báo |
| PW-04.3 trở đi | Xác nhận không khớp; giới hạn byte, OTP reset âm tính, số không tồn tại... | **Chưa kiểm chứng (bỏ qua)** | Không có kết quả test được cung cấp |
| PW-MGMT tổng thể | Forgot/Reset/Change Password | **PASS theo phạm vi báo cáo** | Luồng chính PASS; chưa bao phủ hết test lỗi |
| ACCOUNT-DELETE | DELETE `/api/v1/users/me` | **PASS theo giả định nghiệm thu của nhóm** | Chưa có kết quả Postman/DB xóa thực tế |

### 7.3. Đầu ra cần bổ sung khi nghiệm thu chính thức

- Ảnh Postman hoặc automated test log cho ca Password Management âm tính chưa thực hiện.
- Bằng chứng xóa một **tài khoản thử nghiệm riêng**: `200 OK`, User không còn trong `users`, cascade hoạt động, Access/Refresh Token cũ bị từ chối, Login không còn thành công.
- Integration test đồng thời: hai Refresh dùng cùng token, Logout vs Refresh, hai request OTP, Reset Password vs Login/Change.

> Không tạo minh chứng kiểm thử hoặc hình ảnh giả. Ma trận đã tách **trạng thái báo cáo theo yêu cầu** khỏi **chứng cứ chạy test thực tế**.

---

## 8. BÀN GIAO API CHO THÀNH VIÊN ANDROID

### 8.1. Phạm vi bàn giao

Backend cung cấp các endpoint, DTO JSON, cấu trúc `ApiResponse`, quy tắc Bearer/Refresh Token, trạng thái HTTP và nghiệp vụ. Thành viên Android phụ trách Retrofit/OkHttp hoặc client HTTP tương đương, UI, bảo vệ token trong local storage và điều phối tự động làm mới phiên.

### 8.2. Luồng đăng ký/đăng nhập

```text
POST /auth/register
  -> POST /auth/otp/send
  -> [profile dev: đọc OTP từ console backend; production: cần SMS provider]
  -> POST /auth/otp/verify
  -> POST /auth/login
  -> lưu Access Token + Refresh Token theo cơ chế bảo mật Android
  -> GET /auth/me khi cần kiểm tra session
```

### 8.3. Auto-refresh trên Android (CHƯA phải tính năng backend/client đã tích hợp)

```text
Gọi API bảo vệ với Access Token
  ├─ 200 -> tiếp tục UI
  └─ 401 do Access Token hết hạn
       ├─ thử POST /auth/refresh bằng Refresh Token hiện hành (một lần)
       │     ├─ 200 -> lưu ĐỒNG BỘ cả hai token mới -> retry request gốc tối đa một lần
       │     └─ lỗi -> xóa token / điều hướng Login
       └─ tránh nhiều request refresh đồng thời (single-flight)
```

- Access Token có hạn **15 phút**; Refresh Token và AuthSession trượt **7 ngày**.
- Cần tránh refresh đồng thời bằng nhiều request vì backend dùng **rotation**, token cũ không thể dùng lại.
- Logout: dùng **Refresh Token hiện hành** cho `/logout` rồi xóa cả hai token cục bộ.
- Reset/Change Password: các session cũ bị thu hồi, nên client phải đăng nhập lại.
- Android Emulator `10.0.2.2:8081` là định tuyến tới backend chạy trên máy host; Android máy thật cần địa chỉ LAN và cấu hình network security phù hợp. Production bắt buộc HTTPS.
- `GET /auth/me`: schema phản hồi `data` cần xác nhận thêm từ code Controller cuối trước khi tạo model Android.
- **Không** lưu token vào log, commit token thật vào Git hoặc đưa secret JWT vào ứng dụng client.

### 8.4. Biến môi trường Postman gợi ý

```text
baseUrl      = http://localhost:8081
accessToken  = <ACCESS_TOKEN_MOI_NHAT>
refreshToken = <REFRESH_TOKEN_MOI_NHAT>
```

Postman script chỉ nên đọc `response.data.accessToken`/`refreshToken` khi `data` là object và thuộc response Login/Refresh thành công; không gắn script đọc token cho các endpoint trả `data:null` như Send OTP, Forgot Password hoặc Delete Account.

---

## 9. RỦI RO VÀ GIỚI HẠN CÒN LẠI

1. **OTP đang ở chế độ MOCK:** `MockOtpSender` in OTP ra console trong profile `dev`; chưa tích hợp nhà cung cấp SMS và không được bật profile này trong production.
2. **Không có bằng chứng đủ về rate limiting toàn cục:** logic cooldown/attempt của OTP không thay thế giới hạn request theo IP, User, thiết bị; Login và Forgot Password vẫn cần bảo vệ khỏi brute force và abuse.
3. **Sliding session chưa có thời hạn tuyệt đối:** refresh hợp lệ liên tục có thể kéo dài phiên vô hạn nếu không bổ sung trần thời gian/session.
4. **Cạnh tranh đồng thời:** đã cấu hình khóa bi quan trong Repository và transaction, nhưng chưa có integration tests chứng minh an toàn cho mọi race condition.
5. **Revocation phụ thuộc DB:** JWT Filter truy vấn Session mỗi lần kiểm tra API bảo vệ; cần đánh giá tải, tính sẵn sàng PostgreSQL và tối ưu chỉ mục theo điều kiện truy vấn.
6. **Reset/Change/Deletion:** các API thao tác nhạy cảm cần audit log không lộ password/OTP/token, chống enumeration và cảnh báo người dùng khi thay đổi thông tin bảo mật.
7. **Delete Account:** cơ chế cascade đã xác nhận cho bảng Authentication, chưa có chính sách xử lý dữ liệu học tập ngoài các bảng được liệt kê; chưa có minh chứng thực thi xóa thật.
8. **`password_reset_tokens`:** có trong database nhưng chưa được chứng minh tham gia nghiệp vụ reset hiện tại; cần rà soát trước khi loại bỏ hoặc mở rộng schema.
9. **Xác thực nội dung response:** schema `/me` chưa xác nhận đầy đủ; một số thông điệp hoặc mã HTTP cần đối chiếu Controller/ExceptionHandler ở commit bàn giao cuối.
10. **Bảo mật vận hành:** dùng HTTPS, quản lý key/secret ngoài Git, backup và migration database, test error handling/timeouts trước production.

---

## 10. CHECKLIST BÀN GIAO BACKEND

### 10.1. Chức năng

- [x] Register bằng số điện thoại; tên riêng, xác nhận mật khẩu, chấp nhận điều khoản
- [x] Login, BCrypt và kiểm tra `phoneVerified`
- [x] JWT Access Token (`900` giây); Refresh Token lưu hash; AuthSession
- [x] Refresh Token Rotation, sliding expiration 7 ngày
- [x] Logout và bảo vệ `/me` bằng JWT + session revocation
- [x] OTP đăng ký (mock): tạo/gửi/xác minh, giới hạn thời hạn, số lần thử, cooldown
- [x] Forgot Password, Reset Password và Change Password (luồng chính đã báo PASS)
- [x] Delete Account: DTO/Service/Controller theo thiết kế, **ghi PASS theo giả định nghiệm thu**, chưa có log kiểm thử độc lập
- [x] SecurityConfig phân quyền Public/Protected cho 11 endpoint
- [x] PostgreSQL FK cascade của bảng Authentication đã được đối chiếu

### 10.2. Chưa nằm trong nghiệm thu production

- [ ] Hoàn tất test âm tính Password Management đã bỏ qua và test Delete Account thực tế
- [ ] Integration test concurrent refresh/OTP/logout/reset
- [ ] Bổ sung rate limiting, audit/log sanitization, quản lý secrets và HTTPS môi trường triển khai
- [ ] Tích hợp SMS OTP thật ngoài profile `dev`
- [ ] Quyết định hạn tuyệt đối của Session
- [ ] Xác nhận `GET /auth/me` response DTO cuối và contract freeze
- [ ] Tích hợp API phía Android, single-flight refresh và secure storage (**do thành viên Android thực hiện**)

**Kết luận:** **Backend Authentication & Account Management của StudyY đã có hợp đồng cho 11 endpoint và đủ để bàn giao việc tích hợp Android theo phạm vi chức năng hiện tại**. Về báo cáo tiến độ, Password Management và Delete Account được xếp **hoàn thành/PASS theo quy ước nghiệm thu của nhóm**; riêng bằng chứng kiểm thử xóa tài khoản và các ca lỗi đã bỏ qua cần bổ sung trước khi tuyên bố kiểm thử đầy đủ hoặc sẵn sàng production.

---

## 11. LỊCH SỬ CẬP NHẬT TÀI LIỆU

| Phiên bản | Ngày       | Nội dung                                                                                                                                                                               |
| --------- | ---------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1.0       | 06/11/2026 | Register, Login, Refresh, Logout, JWT Filter, `/me`; OTP/Password/Delete ở backlog                                                                                                     |
| 2.0       | 06/11/2026 | Thêm OTP Send/Verify, Password Forgot/Reset/Change, Delete Account; cập nhật SecurityConfig, schema DB, ma trận kiểm thử và bàn giao Android; minh bạch tình trạng nghiệm thu giả định |

*Tài liệu kỹ thuật backend. Ví dụ mã OTP/mật khẩu/token chỉ dùng để minh họa, không phải thông tin xác thực thật.*
