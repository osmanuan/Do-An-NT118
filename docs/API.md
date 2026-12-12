# StudyY API — Tài liệu cho lập trình viên

Tài liệu này giải thích **từng API dùng để làm gì**, cần gửi gì lên và nhận về cái gì.
Toàn bộ nội dung viết cho phiên bản backend đang chạy trên VPS.

---

## 1. Thông tin chung

| Mục | Giá trị |
|---|---|
| Base URL (production) | `https://studxy-api.finnvnoi.top/api/v1` |
| Base URL (máy local) | `http://localhost:8081/api/v1` |
| Định dạng dữ liệu | JSON, `Content-Type: application/json; charset=UTF-8` |
| Xác thực | `Authorization: Bearer <access_token>` |
| Thời gian sống Access Token | 15 phút |
| Thời gian sống Refresh Token | 7 ngày (tự động gia hạn mỗi lần refresh) |
| Thời gian sống Admin Token | 8 giờ |
| Thời gian sống Link Token (đăng ký Google) | 15 phút |
| Múi giờ trong response | UTC, dạng ISO-8601 (`2026-11-08T01:23:45Z`) |

App chỉ gọi **một** Base URL. Authentication (cổng 8081) là cổng vào duy nhất: nó kiểm tra JWT rồi
chuyển tiếp sang service phía sau, giữ nguyên method, path, body, header `Authorization` và status.

| Đường dẫn | Service xử lý | Cổng nội bộ |
|---|---|---|
| `/auth/**`, `/users/**`, `/admin/**`, `/health` | Authentication | 8081 |
| `/study-sessions/**`, `/study-goals/**`, `/schedule-events/**` | Time | 8082 |
| `/tests/**`, `/attempts/**`, `/public/tests/**` | Test | 8083 |
| `/flashcards/**` | Flashcard | 8084 |
| `/meetings/**` | Meeting (LiveKit) | 8085 |
| `/groups/**` | Group | 8086 |

Các cổng 8082 đến 8086 chỉ nghe trên `127.0.0.1`, app không gọi trực tiếp. Các route `/internal/**`
chỉ dùng giữa các service và không được proxy ra ngoài, nên không nằm trong tài liệu này.

### 1.1. Khuôn dạng response (envelope)

Mọi endpoint — thành công hay thất bại — đều trả về **cùng một khuôn dạng**:

```json
{
  "success": true,
  "message": "Mô tả ngắn cho người dùng đọc",
  "data": { }
}
```

- `success`: `true` khi thành công, `false` khi có lỗi.
- `message`: câu tiếng Việt, có thể hiển thị trực tiếp trên app.
- `data`: dữ liệu thật. Với lỗi hoặc endpoint không trả dữ liệu thì `data = null`.

> Khi viết app, hãy kiểm tra `success` **và** HTTP status code. Đừng chỉ đọc `data`.

### 1.2. Bảng mã HTTP dùng trong hệ thống

| Mã | Ý nghĩa | Khi nào gặp |
|---|---|---|
| `200` | OK | Gọi thành công |
| `201` | Created | Đăng ký tài khoản thành công |
| `400` | Bad Request | Dữ liệu sai định dạng, mật khẩu không khớp, nghiệp vụ không hợp lệ |
| `401` | Unauthorized | Sai số điện thoại/mật khẩu, token hết hạn hoặc không hợp lệ |
| `403` | Forbidden | Tài khoản chưa xác minh, hoặc đã bị quản trị viên khóa |
| `404` | Not Found | Không tìm thấy tài nguyên (chủ yếu ở API quản trị) |
| `409` | Conflict | TOTP đã được bật trước đó |
| `429` | Too Many Requests | Nhập sai quá nhiều lần (mã TOTP hoặc đăng nhập admin) |
| `500` | Server Error | Lỗi không mong đợi phía server |

---

## 2. Các luồng nghiệp vụ chính

### 2.1. Đăng ký tài khoản + thiết lập Google Authenticator

Điểm quan trọng: **hệ thống không gửi SMS/email OTP**. Việc xác minh dùng TOTP
(mã 6 số đổi mỗi 30 giây) theo chuẩn RFC 6238.

**Email là bắt buộc khi đăng ký** và là định danh đăng nhập thứ hai (cạnh số điện
thoại). Email được lưu ở dạng chữ thường, **duy nhất** trên toàn hệ thống, nhưng
**không được xác minh** bằng OTP (chưa cấu hình SMTP) — vì vậy đặt lại mật khẩu
vẫn phải dùng TOTP / mã khôi phục, không thể chỉ dựa vào email.

```
1. POST /auth/register  { lastName, firstName, phoneNumber, email, password, confirmPassword, acceptedTerms }
   -> nhận data.totp.secret và data.totp.otpauthUri
2. App vẽ QR từ otpauthUri, người dùng quét bằng Google Authenticator
3. POST /auth/totp/confirm  { phoneNumber, code }
   -> tài khoản được kích hoạt (phoneVerified = true)
   -> nhận 10 mã khôi phục, CHỈ HIỆN MỘT LẦN
4. POST /auth/login  { phoneNumber | email, password }
   -> nhận accessToken + refreshToken
```

Thứ tự này là bắt buộc: **chưa gọi `/auth/totp/confirm` thì `/auth/login` trả 403**.

### 2.2. Đăng nhập và gia hạn phiên

- `/auth/login` nhận **số điện thoại hoặc email** + mật khẩu, trả về cặp token.
- Access token hết hạn sau 15 phút; app gọi `/auth/refresh` để lấy cặp mới.
- Mỗi lần refresh, refresh token cũ bị thu hồi và trả về refresh token mới
  (rotate token — chống đánh cắp token).
- Refresh token hết hạn hoặc bị thu hồi → phải đăng nhập lại.

### 2.3. Quên mật khẩu

```
1. POST /auth/password/forgot   { phoneNumber }     -> luôn trả 200 (không lộ tài khoản có tồn tại hay không)
2. POST /auth/password/reset    { phoneNumber, code, newPassword, confirmPassword }
   -> code là mã 6 số trong Google Authenticator HOẶC một mã khôi phục
```

Mã khôi phục dùng một lần. Nếu đặt mật khẩu mới **trùng mật khẩu cũ**, hệ thống
báo lỗi 400 và **không** tiêu tốn mã xác thực vừa nhập.

### 2.4. Đổi mật khẩu khi đang đăng nhập

`POST /auth/password/change` yêu cầu access token. Sau khi đổi thành công, **mọi
phiên đăng nhập bị thu hồi** — app phải đăng nhập lại.

Tài khoản tạo bằng Google có thể **chưa có mật khẩu** (`hasPassword = false` trong
`/auth/me`). Với các tài khoản đó, `currentPassword` được phép bỏ trống — đây là
lần **đặt mật khẩu đầu tiên**. Tài khoản đã có mật khẩu mà bỏ trống
`currentPassword` sẽ nhận lỗi `400`.

### 2.5. Đăng nhập bằng Google (Flow A — Credential Manager)

Backend xác minh **ID token** do Google phát hành, nên app **không cần client
secret** và không phải mở trình duyệt. Android dùng Credential Manager để lấy ID
token, gửi lên `POST /auth/oauth/google`.

```
1. App: Credential Manager -> ID token của Google
2. POST /auth/oauth/google  { idToken }
   ├─ Tài khoản đã hoàn tất  -> 200, data.onboardingRequired = false, có session
   └─ Tài khoản mới/chưa xong -> 200, data.onboardingRequired = true,
                                  data.linkToken (sống 15 phút),
                                  data.nextStep = "PHONE" hoặc "TOTP"
3. Nếu nextStep = "PHONE":  POST /auth/oauth/google/phone
   -> gắn số điện thoại, nhận secret + otpauthUri để vẽ QR
4. Nếu nextStep = "TOTP" (đã gắn SĐT nhưng thoát giữa lúc quét QR):
   POST /auth/oauth/google/phone/resume { linkToken }
   -> nhận lại secret + otpauthUri mới
5. POST /auth/oauth/google/phone/confirm { linkToken, code }
   -> kích hoạt tài khoản, nhận session + 10 mã khôi phục
```

Những điểm cần nhớ khi viết app:

- `linkToken` **không phải** access token: nó chỉ dùng cho đúng 3 endpoint ở trên
  và hết hạn sau **15 phút**. Khi `onboardingRequired = true` thì `session = null`,
  nghĩa là app **chưa đăng nhập** và không được gọi các API cần token.
- Tài khoản Google **bắt buộc liên kết số điện thoại** vì StudyY dùng số điện
  thoại làm tên đăng nhập. Số điện thoại đã có người dùng sẽ bị từ chối (`400`).
- Tài khoản Google vẫn phải qua bước TOTP y như đăng ký thường, nên lần đăng nhập
  Google đầu tiên kết thúc bằng màn hình **mã khôi phục**.
- Email Google **không được tự động gộp** vào tài khoản có cùng email. Đây là chủ
  đích: tránh việc kẻ tấn công chiếm tài khoản chỉ vì trùng email. Nếu email đã
  thuộc một tài khoản đăng ký thường, bước 1 trả `409` và app phải hướng dẫn
  người dùng đăng nhập bằng số điện thoại + mật khẩu.
- Nếu người dùng hủy bảng chọn tài khoản Google, app **không hiện lỗi** — đó là
  thao tác bình thường.

---

## 3. Danh sách API

### 3.1. Nhóm xác thực người dùng — `/auth`

| # | Method | Đường dẫn | Mục đích | Cần token |
|---|---|---|---|---|
| 1 | POST | `/auth/register` | Tạo tài khoản mới và trả về secret TOTP | Không |
| 2 | POST | `/auth/totp/confirm` | Xác nhận mã 6 số, kích hoạt tài khoản, cấp mã khôi phục | Không |
| 3 | POST | `/auth/totp/setup` | Cấp lại secret TOTP khi chưa xác nhận (hoặc sau khi admin reset) | Không |
| 4 | POST | `/auth/login` | Đăng nhập bằng số điện thoại **hoặc email** + mật khẩu | Không |
| 5 | POST | `/auth/refresh` | Đổi refresh token lấy cặp token mới | Không |
| 6 | POST | `/auth/logout` | Thu hồi phiên hiện tại | Không |
| 7 | GET | `/auth/me` | Lấy hồ sơ người dùng đang đăng nhập | Có |
| 8 | POST | `/auth/password/forgot` | Bắt đầu luồng quên mật khẩu | Không |
| 9 | POST | `/auth/password/reset` | Đặt lại mật khẩu bằng mã TOTP / mã khôi phục | Không |
| 10 | POST | `/auth/password/change` | Đổi mật khẩu khi đang đăng nhập (hoặc đặt mật khẩu lần đầu cho tài khoản Google) | Có |
| 11 | POST | `/auth/oauth/google` | Đăng nhập bằng Google ID token; trả session hoặc bước đăng ký tiếp theo | Không |
| 12 | POST | `/auth/oauth/google/phone` | Liên kết số điện thoại cho tài khoản Google vừa tạo (bước 2) | Không (dùng `linkToken`) |
| 13 | POST | `/auth/oauth/google/phone/resume` | Lấy lại mã QR TOTP khi thoát giữa lúc quét (bước 2b) | Không (dùng `linkToken`) |
| 14 | POST | `/auth/oauth/google/phone/confirm` | Xác nhận mã TOTP, kích hoạt tài khoản Google, cấp session + mã khôi phục | Không (dùng `linkToken`) |
| 15 | DELETE | `/users/me` | Xóa vĩnh viễn tài khoản của chính mình | Có |
| 16 | GET | `/health` | Kiểm tra API còn sống | Không |
| 17 | POST | `/auth/passkeys/login/options` | Xin challenge để đăng nhập bằng mã khóa (không cần tài khoản) | Không |
| 18 | POST | `/auth/passkeys/login/finish` | Gửi chữ ký của mã khóa, nhận phiên đăng nhập | Không |
| 19 | POST | `/auth/passkeys/register/options` | Xin challenge để tạo mã khóa mới | Có |
| 20 | POST | `/auth/passkeys/register/finish` | Lưu mã khóa vừa tạo | Có |
| 21 | GET | `/auth/passkeys` | Danh sách mã khóa của chính mình | Có |
| 22 | DELETE | `/auth/passkeys/{id}` | Xóa một mã khóa của chính mình | Có |
| 23 | PUT | `/users/me` | Sửa họ và tên | Có |
| 24 | PUT | `/users/me/phone` | Đổi số điện thoại (cần mã TOTP) | Có |
| 25 | POST | `/users/me/google` | Liên kết Google vào tài khoản đang đăng nhập | Có |
| 26 | PUT | `/users/me/avatar` | Tải ảnh đại diện lên (body là byte ảnh) | Có |
| 27 | DELETE | `/users/me/avatar` | Xóa ảnh đại diện tự tải | Có |
| 28 | GET | `/users/{id}/avatar` | Xem ảnh đại diện của một người | Có |

Chi tiết mã khóa (passkey) ở mục 3.1.1, hồ sơ và ảnh đại diện ở mục 3.1.2.

---

#### 1. `POST /auth/register` — Đăng ký

**Dùng để:** tạo tài khoản mới. Trả về secret TOTP để app vẽ QR cho
Google Authenticator. Tài khoản ở trạng thái **chưa xác minh** cho tới khi
gọi `/auth/totp/confirm`.

**Request**

```json
{
  "lastName": "Nguyễn",
  "firstName": "An",
  "phoneNumber": "0901234567",
  "email": "an.nguyen@example.com",
  "password": "MatKhau123",
  "confirmPassword": "MatKhau123",
  "acceptedTerms": true
}
```

| Trường | Bắt buộc | Ràng buộc |
|---|---|---|
| `lastName` | Có | Tối đa 100 ký tự |
| `firstName` | Có | Tối đa 100 ký tự |
| `phoneNumber` | Có | Đúng 10 số, bắt đầu bằng `03/05/07/08/09` |
| `email` | Có | Định dạng email hợp lệ, tối đa 255 ký tự, **duy nhất** (không phân biệt hoa/thường) |
| `password` | Có | 8–72 ký tự, tối đa 72 **byte** UTF-8 |
| `confirmPassword` | Có | Phải trùng `password` |
| `acceptedTerms` | Có | Phải là `true` |

**Response `201`**

```json
{
  "success": true,
  "message": "Đăng ký thành công. Vui lòng xác minh bằng Google Authenticator.",
  "data": {
    "userId": 12,
    "phoneNumber": "0901234567",
    "email": "an.nguyen@example.com",
    "phoneVerified": false,
    "verificationRequired": true,
    "totp": {
      "userId": 12,
      "phoneNumber": "0901234567",
      "secret": "JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP",
      "otpauthUri": "otpauth://totp/StudyY:0901234567?secret=JBSW...&issuer=StudyY&algorithm=SHA1&digits=6&period=30",
      "issuer": "StudyY",
      "algorithm": "SHA1",
      "digits": 6,
      "periodSeconds": 30
    }
  }
}
```

**Lỗi thường gặp**

| Mã | message |
|---|---|
| 400 | `Email không được để trống` |
| 400 | `Email không hợp lệ` |
| 400 | `Email đã được đăng ký` |
| 400 | `Số điện thoại đã được đăng ký` |
| 400 | `Mật khẩu xác nhận không khớp` |
| 400 | `Bạn chưa chấp nhận điều khoản sử dụng` |
| 400 | `Mật khẩu vượt quá 72 byte` |
| 400 | `Số điện thoại không hợp lệ` |

---

#### 2. `POST /auth/totp/confirm` — Kích hoạt tài khoản

**Dùng để:** kiểm tra mã 6 số đầu tiên từ Google Authenticator. Nếu đúng:
bật `totpEnabled`, đánh dấu số điện thoại đã xác minh, và sinh **10 mã khôi phục**
(chỉ trả về đúng một lần — app phải cho người dùng lưu lại).

**Request**

```json
{ "phoneNumber": "0901234567", "code": "123456" }
```

**Response `200`**

```json
{
  "success": true,
  "message": "Xác minh thành công",
  "data": {
    "totpEnabled": true,
    "phoneVerified": true,
    "recoveryCodes": [
      "7QF4G-TU26X", "B2K9M-PQ4RT", "..."
    ]
  }
}
```

**Lỗi thường gặp**

| Mã | message |
|---|---|
| 400 | `Mã xác thực không đúng hoặc đã hết hiệu lực` |
| 429 | `Bạn đã nhập sai quá số lần cho phép. Vui lòng thử lại sau 15 phút` |

> Sai 5 lần liên tiếp sẽ khóa nhập mã trong 15 phút.

---

#### 3. `POST /auth/totp/setup` — Cấp lại secret TOTP

**Dùng để:** lấy secret mới khi người dùng đã đăng ký nhưng chưa kịp quét QR,
hoặc sau khi quản trị viên đặt lại TOTP cho tài khoản.

**Request**

```json
{ "phoneNumber": "0901234567", "password": "MatKhau123" }
```

**Response `200`**: giống khối `totp` trong response đăng ký.

| Mã | message |
|---|---|
| 401 | `Số điện thoại/email hoặc mật khẩu không chính xác` |
| 409 | `Tài khoản đã bật xác thực hai lớp` |

---

#### 4. `POST /auth/login` — Đăng nhập

**Dùng để:** đổi **số điện thoại hoặc email** + mật khẩu thành cặp token.

Không có bước nhập mã TOTP khi đăng nhập — TOTP chỉ dùng cho đăng ký và
quên mật khẩu.

**Request** — dùng `phoneNumber`:

```json
{ "phoneNumber": "0901234567", "password": "MatKhau123" }
```

**Request** — dùng `email`:

```json
{ "email": "an.nguyen@example.com", "password": "MatKhau123" }
```

| Trường | Bắt buộc | Ghi chú |
|---|---|---|
| `phoneNumber` | Một trong hai | Số điện thoại đã đăng ký |
| `email` | Một trong hai | Không phân biệt hoa/thường |
| `password` | Có | Mật khẩu |

Nếu gửi cả hai, `email` được ưu tiên. Thiếu cả hai → `400`.

**Response `200`**

```json
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIs...",
    "refreshToken": "9f1c2d...",
    "tokenType": "Bearer",
    "expiresInSeconds": 900
  }
}
```

| Mã | message |
|---|---|
| 400 | `Vui lòng nhập số điện thoại hoặc email` |
| 401 | `Số điện thoại/email hoặc mật khẩu không chính xác` |
| 403 | `Số điện thoại chưa được xác minh` |
| 403 | `Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.` |

**Lỗi thường gặp**

| Mã | message | Cách xử lý trên app |
|---|---|---|
| 401 | `Số điện thoại/email hoặc mật khẩu không chính xác` | Báo sai thông tin đăng nhập |
| 403 | `Số điện thoại chưa được xác minh` | Chuyển sang màn hình nhập mã TOTP |
| 403 | `Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.` | Hiển thị thông báo khóa |

---

#### 5. `POST /auth/refresh` — Gia hạn token

**Dùng để:** lấy access token mới khi token cũ hết hạn (15 phút). Mỗi lần gọi,
refresh token cũ bị vô hiệu hóa và trả về refresh token mới.

**Request**

```json
{ "refreshToken": "9f1c2d..." }
```

**Response `200`**: giống response của `/auth/login`.

| Mã | message |
|---|---|
| 401 | `Refresh Token không hợp lệ hoặc đã hết hạn` |
| 403 | `Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.` |

> App phải lưu **cả hai** token mới. Dùng lại refresh token cũ sẽ nhận 401.

---

#### 6. `POST /auth/logout` — Đăng xuất

**Dùng để:** thu hồi phiên hiện tại trên server.

**Request**

```json
{ "refreshToken": "9f1c2d..." }
```

**Response `200`**

```json
{ "success": true, "message": "Đăng xuất thành công", "data": null }
```

---

#### 7. `GET /auth/me` — Hồ sơ người dùng

**Dùng để:** hiển thị tên, số điện thoại và trạng thái bảo mật ở màn hình Profile.

**Header:** `Authorization: Bearer <accessToken>`

**Response `200`**

```json
{
  "success": true,
  "message": "Xác thực thành công",
  "data": {
    "id": 12,
    "phoneNumber": "0901234567",
    "email": "an.nguyen@example.com",
    "firstName": "An",
    "lastName": "Nguyễn",
    "phoneVerified": true,
    "totpEnabled": true,
    "hasPassword": true,
    "googleLinked": false,
    "avatarVersion": 1796040844000,
    "avatarUrl": null
  }
}
```

| Trường | Ý nghĩa |
|---|---|
| `phoneNumber` | Có thể `null` với tài khoản Google chưa liên kết số điện thoại |
| `googleLinked` | `true` khi tài khoản đã gắn với một tài khoản Google |
| `avatarVersion` | Mốc phiên bản ảnh tự tải lên (epoch ms), `null` nếu chưa có. Dùng làm khóa cache, đổi giá trị thì tải lại ảnh ở `GET /users/{id}/avatar` |
| `avatarUrl` | Ảnh do Google cung cấp, dùng khi chưa tự tải ảnh lên. Có thể `null` |
| `email` | Email nhập lúc đăng ký, hoặc email Google. `null` với tài khoản tạo trước phiên bản có email |
| `hasPassword` | `false` với tài khoản Google chưa đặt mật khẩu → app hiện **Đặt mật khẩu** thay vì **Đổi mật khẩu** |

| Mã | message |
|---|---|
| 401 | `Chưa được xác thực` / `Access Token không hợp lệ hoặc đã hết hạn` |

---

#### 8. `POST /auth/password/forgot` — Bắt đầu quên mật khẩu

**Dùng để:** thông báo cho người dùng bước tiếp theo. Endpoint này **không gửi**
SMS/email và **luôn trả 200**, kể cả khi số điện thoại không tồn tại — để kẻ tấn
công không dò được tài khoản nào có thật.

**Request**

```json
{ "phoneNumber": "0901234567" }
```

**Response `200`**

```json
{
  "success": true,
  "message": "Nếu tài khoản hợp lệ, hãy nhập mã từ Google Authenticator",
  "data": null
}
```

---

#### 9. `POST /auth/password/reset` — Đặt lại mật khẩu

**Dùng để:** đặt mật khẩu mới khi người dùng quên. `code` có thể là mã 6 số
trong Google Authenticator **hoặc** một mã khôi phục (`XXXXX-XXXXX`).

**Request**

```json
{
  "phoneNumber": "0901234567",
  "code": "7QF4G-TU26X",
  "newPassword": "MatKhauMoi456",
  "confirmPassword": "MatKhauMoi456"
}
```

**Response `200`**

```json
{ "success": true, "message": "Đặt lại mật khẩu thành công", "data": null }
```

| Mã | message | Ghi chú |
|---|---|---|
| 400 | `Mã xác thực không đúng hoặc đã hết hiệu lực` | Mã sai hoặc đã dùng |
| 400 | `Mật khẩu mới không được trùng mật khẩu cũ` | Không tiêu tốn mã |
| 429 | `Bạn đã nhập sai quá số lần cho phép. Vui lòng thử lại sau 15 phút` | Sai 5 lần |

---

#### 10. `POST /auth/password/change` — Đổi / đặt mật khẩu

**Dùng để:** người dùng đang đăng nhập tự đổi mật khẩu.
Sau khi thành công, **tất cả phiên bị thu hồi** → app phải đăng nhập lại.

**Header:** `Authorization: Bearer <accessToken>`

**Request**

```json
{
  "currentPassword": "MatKhau123",
  "newPassword": "MatKhauMoi456",
  "confirmPassword": "MatKhauMoi456"
}
```

Với tài khoản tạo bằng Google **chưa có mật khẩu** (`hasPassword = false`),
bỏ hẳn `currentPassword` — đây là lần đặt mật khẩu đầu tiên:

```json
{
  "newPassword": "MatKhauMoi456",
  "confirmPassword": "MatKhauMoi456"
}
```

**Response `200`**

```json
{
  "success": true,
  "message": "Đổi mật khẩu thành công. Vui lòng đăng nhập lại",
  "data": null
}
```

| Mã | message |
|---|---|
| 400 | `Mật khẩu hiện tại không chính xác` |
| 400 | `Mật khẩu mới không được trùng mật khẩu cũ` |

---

#### 11. `POST /auth/oauth/google` — Đăng nhập bằng Google

**Dùng để:** đổi **Google ID token** thành phiên StudyY, hoặc biết được người
dùng còn thiếu bước nào để hoàn tất đăng ký.

Backend xác minh chữ ký RS256 bằng bộ khóa công khai của Google
(`https://www.googleapis.com/oauth2/v3/certs`), kiểm tra `issuer` và `audience`.
**App không cần client secret.**

**Request**

```json
{ "idToken": "eyJhbGciOiJSUzI1NiIsImtpZCI6..." }
```

**Response `200` — tài khoản đã hoàn tất**

```json
{
  "success": true,
  "message": "Đăng nhập Google thành công",
  "data": {
    "onboardingRequired": false,
    "nextStep": "DONE",
    "linkToken": null,
    "linkTokenExpiresInSeconds": 0,
    "account": {
      "userId": 12,
      "fullName": "Nguyễn Văn An",
      "email": "an.nguyen@gmail.com",
      "phoneNumber": "0901234567",
      "avatarUrl": "https://lh3.googleusercontent.com/..."
    },
    "session": {
      "accessToken": "eyJhbGciOiJIUzI1NiIs...",
      "refreshToken": "9f1c2d...",
      "tokenType": "Bearer",
      "expiresInSeconds": 900
    }
  }
}
```

**Response `200` — tài khoản mới, cần liên kết số điện thoại**

```json
{
  "success": true,
  "message": "Vui lòng liên kết số điện thoại để hoàn tất đăng ký",
  "data": {
    "onboardingRequired": true,
    "nextStep": "PHONE",
    "linkToken": "eyJhbGciOiJIUzI1NiIs...",
    "linkTokenExpiresInSeconds": 900,
    "account": {
      "userId": 21,
      "fullName": "Nguyễn Văn An",
      "email": "an.nguyen@gmail.com",
      "phoneNumber": null,
      "avatarUrl": "https://lh3.googleusercontent.com/..."
    },
    "session": null
  }
}
```

- `nextStep = "PHONE"`: chưa có số điện thoại → gọi `/auth/oauth/google/phone`.
- `nextStep = "TOTP"`: đã có số điện thoại nhưng chưa xác nhận TOTP → gọi
  `/auth/oauth/google/phone/resume` để lấy lại QR.
- `session = null` khi `onboardingRequired = true`: **app chưa đăng nhập được**.

| Mã | message |
|---|---|
| 400 | `Thiếu mã đăng nhập Google` |
| 401 | `Mã đăng nhập Google không hợp lệ hoặc đã hết hạn` |
| 403 | `Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.` |
| 503 | `Máy chủ chưa cấu hình đăng nhập Google` |

> `linkToken` sống **15 phút** và chỉ dùng được cho 3 endpoint bên dưới.

---

#### 12. `POST /auth/oauth/google/phone` — Liên kết số điện thoại

**Dùng để:** gắn số điện thoại cho tài khoản Google vừa tạo. Đây là bước **bắt
buộc** vì StudyY dùng số điện thoại làm tên đăng nhập.

**Request**

```json
{
  "linkToken": "eyJhbGciOiJIUzI1NiIs...",
  "phoneNumber": "0901234567",
  "lastName": "Nguyễn",
  "firstName": "An"
}
```

**Response `201`**

```json
{
  "success": true,
  "message": "Đã liên kết số điện thoại. Vui lòng quét mã QR.",
  "data": {
    "userId": 21,
    "phoneNumber": "0901234567",
    "totp": {
      "userId": 21,
      "phoneNumber": "0901234567",
      "secret": "JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP",
      "otpauthUri": "otpauth://totp/StudyY:0901234567?secret=...&issuer=StudyY",
      "issuer": "StudyY",
      "algorithm": "SHA1",
      "digits": 6,
      "periodSeconds": 30
    }
  }
}
```

| Mã | message |
|---|---|
| 400 | `Số điện thoại không hợp lệ` |
| 400 | `Số điện thoại đã được đăng ký` |
| 401 | `Phiên liên kết không hợp lệ hoặc đã hết hạn` |
| 401 | `Bạn cần liên kết số điện thoại trước` (khi gọi nhầm thứ tự) |

---

#### 13. `POST /auth/oauth/google/phone/resume` — Lấy lại mã QR

**Dùng để:** người dùng đã liên kết số điện thoại nhưng thoát app giữa lúc quét
QR. Gọi endpoint này để nhận **secret + otpauthUri mới** thay vì phải nhập lại số
điện thoại.

**Request**

```json
{ "linkToken": "eyJhbGciOiJIUzI1NiIs..." }
```

**Response `200`**: cùng cấu trúc với `/auth/oauth/google/phone`.

| Mã | message |
|---|---|
| 400 | `Bạn cần liên kết số điện thoại trước` |
| 400 | `Tài khoản đã bật xác thực hai lớp` |
| 401 | `Phiên liên kết không hợp lệ hoặc đã hết hạn` |

> Endpoint này **không** cấp secret mới cho tài khoản đã kích hoạt, để không vô
> hiệu hóa ứng dụng Authenticator đang dùng.

---

#### 14. `POST /auth/oauth/google/phone/confirm` — Kích hoạt tài khoản Google

**Dùng để:** xác nhận mã 6 số, kích hoạt tài khoản và cấp **phiên đăng nhập thật**
cùng 10 mã khôi phục (chỉ hiện một lần).

**Request**

```json
{ "linkToken": "eyJhbGciOiJIUzI1NiIs...", "code": "123456" }
```

**Response `200`**

```json
{
  "success": true,
  "message": "Kích hoạt tài khoản thành công",
  "data": {
    "session": {
      "accessToken": "eyJhbGciOiJIUzI1NiIs...",
      "refreshToken": "9f1c2d...",
      "tokenType": "Bearer",
      "expiresInSeconds": 900
    },
    "totpEnabled": true,
    "phoneVerified": true,
    "recoveryCodes": ["7QF4G-TU26X", "B2K9M-PQ4RT", "..."]
  }
}
```

| Mã | message |
|---|---|
| 400 | `Mã xác thực không đúng hoặc đã hết hiệu lực` |
| 429 | `Bạn đã nhập sai quá số lần cho phép. Vui lòng thử lại sau 15 phút` |
| 401 | `Phiên liên kết không hợp lệ hoặc đã hết hạn` |

---

#### 15. `DELETE /users/me` — Xóa tài khoản

**Dùng để:** người dùng tự xóa vĩnh viễn tài khoản và toàn bộ dữ liệu liên quan.
Yêu cầu nhập lại mật khẩu để tránh xóa nhầm.

**Header:** `Authorization: Bearer <accessToken>`

**Request**

```json
{ "password": "MatKhau123" }
```

Tài khoản Google **chưa đặt mật khẩu** thì bỏ trống `password` (hoặc gửi `""`).

**Response `200`**

```json
{ "success": true, "message": "Tài khoản đã được xóa", "data": null }
```

| Mã | message |
|---|---|
| 400 | `Mật khẩu xác nhận không chính xác` |

---

#### 16. `GET /health` — Kiểm tra tình trạng API

**Dùng để:** monitoring, kiểm tra sau khi deploy. Không trả dữ liệu nhạy cảm.

```json
{
  "success": true,
  "message": "API đang hoạt động",
  "data": { "status": "UP", "time": "2026-11-08T01:23:45Z" }
}
```

---

### 3.1.1. Đăng nhập bằng mã khóa (passkey / WebAuthn) — `/auth/passkeys`

Thay cho nút "Tiếp tục với Google" trên màn đăng nhập. Người dùng đăng nhập bằng
vân tay / khóa màn hình, không nhập tài khoản. Server dùng thư viện Yubico
`webauthn-server-core` để kiểm tra chữ ký, challenge, rpId, origin và bộ đếm chữ ký.

**Luồng đăng nhập (không cần token)**

```
1. POST /auth/passkeys/login/options          -> { requestId, options }
2. App đưa `options` cho Credential Manager (GetPublicKeyCredentialOption)
3. POST /auth/passkeys/login/finish { requestId, credential }  -> LoginResponse
```

**Luồng tạo mã khóa (đã đăng nhập, `Authorization: Bearer ...`)**

```
1. POST /auth/passkeys/register/options       -> { requestId, options }
2. App đưa `options` cho Credential Manager (CreatePublicKeyCredentialRequest)
3. POST /auth/passkeys/register/finish { requestId, credential, name? }  -> PasskeyInfo
```

`options` là **chuỗi JSON** đã bỏ lớp `publicKey`, đưa thẳng cho Credential Manager.
`credential` là chuỗi JSON `authenticationResponseJson` / `registrationResponseJson`
mà Credential Manager trả về, gửi nguyên văn. `requestId` dùng **một lần**, hết hạn
sau 5 phút (`app.passkey.challenge-ttl`); gửi sai thì phải xin options mới.

**Response `/login/options`** (`200`)

```json
{
  "success": true,
  "message": "Sẵn sàng đăng nhập bằng mã khóa",
  "data": {
    "requestId": "mZ1...",
    "options": "{\"challenge\":\"...\",\"rpId\":\"example.com\",\"userVerification\":\"required\",...}"
  }
}
```

**Response `/login/finish`** (`200`): cùng hình dạng `LoginResponse` với `/auth/login`

```json
{
  "success": true,
  "message": "Đăng nhập thành công",
  "data": { "accessToken": "...", "refreshToken": "...", "tokenType": "Bearer", "expiresInSeconds": 900 }
}
```

**Response `/register/finish`** (`201`)

```json
{ "success": true, "message": "Đã tạo mã khóa",
  "data": { "id": 3, "name": "Mã khóa 1", "createdAt": "2026-11-16T13:00:00Z", "lastUsedAt": null } }
```

`GET /auth/passkeys` trả mảng `PasskeyInfo`; `DELETE /auth/passkeys/{id}` trả `200`.
Mỗi người dùng tối đa 10 mã khóa.

| Mã | Khi nào |
|---|---|
| 400 | `requestId` hết hạn / đã dùng, chữ ký đăng ký sai, đạt 10 mã khóa |
| 401 | Chữ ký đăng nhập sai, challenge sai, mã khóa không tồn tại (`Mã khóa không hợp lệ`) |
| 403 | Tài khoản bị khóa, hoặc số điện thoại chưa xác minh |
| 404 | `DELETE` mã khóa không tồn tại hoặc của người khác |
| 429 | Vượt giới hạn tốc độ: đăng nhập theo IP (60 lượt / 15 phút), tạo mã khóa theo người dùng (20 / 15 phút) |
| 503 | Máy chủ chưa đặt `app.passkey.rp-id` |

**Cấu hình máy chủ** (`application.example.properties`, mục 8)

| Property | Ý nghĩa |
|---|---|
| `app.passkey.rp-id` | Domain làm Relying Party ID, ví dụ `example.com`. Để trống = tắt tính năng (503) |
| `app.passkey.rp-name` | Tên hiển thị, mặc định `StudyY` |
| `app.passkey.origins` | Danh sách origin được chấp nhận, ngăn cách bằng dấu phẩy. App Android có dạng `android:apk-key-hash:<base64url của SHA-256 chứng chỉ ký>` |
| `app.passkey.challenge-ttl` | Hạn của challenge, mặc định `PT5M` |

Origin của bản debug hiện tại (keystore debug):
`android:apk-key-hash:IDyoG8CCIYDva2aCpHK0vatgfmEsxErPxTMhA_AhFRc`.
Bản release ký bằng keystore khác nên phải thêm origin tương ứng.

**Điều kiện để chạy trên thiết bị thật**

1. `rp-id` phải là domain người vận hành kiểm soát (không dùng IP, `localhost`, `10.0.2.2`).
2. Domain đó phải phục vụ `https://<rp-id>/.well-known/assetlinks.json` (mẫu ở
   [`passkeys-assetlinks.json`](passkeys-assetlinks.json)), khai báo package
   `com.doan.studyy`, SHA-256 chứng chỉ ký và quan hệ
   `delegate_permission/common.get_login_creds`. Không có file này, Credential
   Manager từ chối ngay trên thiết bị.
3. Bảng `passkey_credentials` đã có sẵn trong `database/schema.sql`.
4. Kho challenge nằm **trong bộ nhớ** của tiến trình: đúng với một instance (VPS hiện
   tại). Chạy nhiều instance phải chuyển sang Redis hoặc bảng DB; khởi động lại server
   chỉ làm người dùng phải thử lại.
5. Domain trong `app.passkey.rp-id`, trong trường `rpId` của `options` và domain phục vụ
   `assetlinks.json` phải là cùng một giá trị.

---

### 3.1.2. Hồ sơ và ảnh đại diện — `/users`

Mọi endpoint ở đây cần `Authorization: Bearer <accessToken>`. Các endpoint sửa hồ sơ trả về hồ sơ mới,
cùng khuôn dạng với `GET /auth/me`.

| Method | Đường dẫn | Mục đích |
|---|---|---|
| PUT | `/users/me` | Sửa họ và tên |
| PUT | `/users/me/phone` | Đổi số điện thoại |
| POST | `/users/me/google` | Liên kết Google |
| PUT | `/users/me/avatar` | Đặt ảnh đại diện |
| DELETE | `/users/me/avatar` | Xóa ảnh đại diện tự tải |
| GET | `/users/{id}/avatar` | Lấy ảnh đại diện của người dùng `id` |
| DELETE | `/users/me` | Xóa tài khoản (mục 15) |

**Sửa họ tên** — `PUT /users/me`

```json
{ "lastName": "Nguyễn", "firstName": "An" }
```

Chỉ hai trường này sửa được, và **cả hai đều phải gửi** (trường không đổi thì gửi lại giá trị hiện tại). Số
điện thoại và email là định danh đăng nhập nên không sửa ở đây. Mỗi trường tối đa 100 ký tự, bắt đầu bằng chữ cái,
chỉ chứa chữ cái, khoảng trắng và `. ' -`. Cho phép chuỗi rỗng vì tài khoản Google có thể chưa có tên. `null` hoặc ký
tự không hợp lệ trả `400`.

**Đổi số điện thoại** — `PUT /users/me/phone`

```json
{ "newPhone": "0938777103", "code": "123456" }
```

`code` là mã TOTP 6 số hiện tại, nên tài khoản **phải bật TOTP trước**. Đổi thành công thì **mọi phiên đăng nhập
bị thu hồi** (kể cả access token đang dùng), app phải đăng nhập lại.

| Mã | message |
|---|---|
| 400 | `Số điện thoại không hợp lệ` / `Bạn cần bật xác thực hai lớp (TOTP) trước` / `Mã xác thực không đúng` / `Số điện thoại mới trùng số hiện tại` |
| 409 | `Số điện thoại này đã được dùng bởi tài khoản khác` |
| 429 | `Nhập sai quá nhiều lần. Vui lòng thử lại sau` |

**Liên kết Google** — `POST /users/me/google`

```json
{ "idToken": "<google-id-token>" }
```

Chỉ liên kết được **một lần**, không đổi sang tài khoản Google khác. Nếu tài khoản chưa có email thì email Google được
điền vào.

| Mã | message |
|---|---|
| 401 | ID token sai hoặc hết hạn / `Email Google chưa được xác minh` |
| 409 | `Tài khoản đã liên kết Google, không thể thay đổi` / `Tài khoản Google này đã liên kết với tài khoản khác` / `Email Google này đã thuộc tài khoản khác` |
| 503 | Server chưa cấu hình Google |

**Ảnh đại diện** — `PUT /users/me/avatar`

Gửi **byte ảnh** thẳng trong body (không dùng multipart), tối đa **2 MB**, chỉ nhận JPEG, PNG hoặc WebP. Server nhận
diện loại ảnh từ chính các byte đầu tệp, không tin `Content-Type`. Thành công trả hồ sơ mới có `avatarVersion` cập nhật.

| Mã | message |
|---|---|
| 400 | `Ảnh tối đa 2 MB` / `Chỉ hỗ trợ ảnh JPEG, PNG hoặc WebP` / `Chưa chọn ảnh` |

`DELETE /users/me/avatar` xóa ảnh tự tải, hiển thị quay về ảnh Google (`avatarUrl`) hoặc chữ cái đầu.

`GET /users/{id}/avatar` trả byte ảnh. Người dùng đăng nhập nào cũng xem được ảnh của người khác (ví dụ
thành viên cùng nhóm). Response có `ETag` và `Cache-Control: private, no-cache`: app gửi lại `If-None-Match`
và nhận `304` khi ảnh chưa đổi. Người chưa có ảnh tự tải lên trả `404` `Người dùng chưa có ảnh đại diện`.

---

### 3.2. Nhóm học tập — Time và Flashcard service

Phiên học, mục tiêu và lịch chạy ở Time service (`backend/Time`, cổng 8082); Flashcard chạy ở
Flashcard service (`backend/Flashcard`, cổng 8084, đã tách khỏi Time). App vẫn gọi
qua cùng Base URL production: auth backend chuyển tiếp `/study-sessions/**`, `/study-goals/**`,
`/schedule-events/**` sang Time và `/flashcards/**` sang Flashcard, giữ nguyên header `Authorization`. Mọi
endpoint đều cần token. Response dùng envelope ở mục 1.1. Request `DELETE` thành
công trả `204`, không có body.

Lỗi chung: `400` khi dữ liệu không hợp lệ, `401` khi thiếu hoặc hết hạn token.
Tài nguyên của người khác trả `404` (không tiết lộ là có tồn tại).

#### 3.2.0. Phiên học — `/study-sessions`

Mỗi người dùng chỉ có **một phiên đang hoạt động** tại một thời điểm. Server tính thời gian học, app
không tự cộng bằng đồng hồ máy (chỉnh giờ máy sẽ làm sai số liệu).

| Method | Đường dẫn | Mục đích |
|---|---|---|
| POST | `/study-sessions/start` | Bắt đầu phiên học |
| POST | `/study-sessions/{sessionId}/end` | Kết thúc phiên |
| POST | `/study-sessions/{sessionId}/heartbeat` | Báo "tôi vẫn đang học" |
| POST | `/study-sessions/active/heartbeat` | Heartbeat cho phiên đang hoạt động, không cần nhớ id |
| GET | `/study-sessions/active` | Phiên đang hoạt động |
| POST | `/study-sessions/{sessionId}/face-down` | Úp điện thoại: bắt đầu tính giờ học ngoài app |
| POST | `/study-sessions/{sessionId}/pick-up` | Nhấc điện thoại: tạm dừng tính giờ |
| GET | `/study-sessions/active/outside-study` | Phiên học ngoài app đang hoạt động |
| GET | `/study-sessions/statistics` | Thống kê thời gian học (xem cuối mục 3.2.1) |

**Bắt đầu** — `POST /study-sessions/start`

```json
{ "activityType": "FLASHCARD" }
```

`activityType` là `OUTSIDE_STUDY`, `FLASHCARD`, `TEST` hoặc `GROUP_STUDY`. Phiên `OUTSIDE_STUDY` khởi
đầu ở trạng thái `WAITING` (chưa tính giờ cho đến khi gọi `face-down`); các loại còn lại vào thẳng `STUDYING`.
Nếu người dùng đã có phiên đang hoạt động, server trả **phiên đó** (không báo `409`), để gọi lặp do bấm đúp
hoặc retry sau timeout vô hại.

**Phiên học trả về** (`data` của các endpoint phiên)

```json
{
  "sessionId": 41,
  "activityType": "FLASHCARD",
  "status": "STUDYING",
  "startedAt": "2026-11-20T01:00:00Z",
  "endedAt": null,
  "totalActiveSeconds": 620,
  "currentSegmentSeconds": 620,
  "currentSegmentStartedAt": "2026-11-20T01:00:00Z",
  "serverTime": "2026-11-20T01:10:20Z",
  "lastHeartbeatAt": "2026-11-20T01:10:00Z",
  "closedReason": null
}
```

| Trường | Ý nghĩa |
|---|---|
| `status` | `WAITING`, `STUDYING`, `PAUSED`, `COMPLETED`, `CANCELLED` |
| `totalActiveSeconds` | Tổng giây học hiệu lực, **đã gồm** đoạn đang mở. Do server tính |
| `currentSegmentSeconds` | Số giây của đoạn đang mở, `0` nếu không đang học |
| `serverTime` | Giờ server lúc trả response. App hiển thị `totalActiveSeconds + (now - serverTime)` chỉ để đồng hồ chạy, rồi đồng bộ lại bằng heartbeat |
| `closedReason` | Phiên đã đóng bằng đường nào: `MANUAL` (người dùng kết thúc), `LOGOUT` (đóng khi đăng xuất), `STALE` (job dọn phiên treo do app bị kill, mất mạng, hết pin). `null` khi phiên còn hiệu lực |

**Heartbeat:** gọi mỗi 30 đến 60 giây khi app còn mở. Nếu app biến mất, server chốt thời gian theo heartbeat
cuối thay vì cộng đến lúc người dùng mở lại (mặc định: quá 120 giây không có heartbeat thì job dọn phiên treo đóng phiên,
thời gian chỉ được tính đến heartbeat cuối cộng 60 giây ân hạn, một đoạn không vượt quá 12 giờ). Heartbeat gọi lặp vô hại; phiên đã kết thúc thì trả lại trạng thái cuối.

`GET /study-sessions/active`, `POST /study-sessions/active/heartbeat` và
`GET /study-sessions/active/outside-study` trả **`204` không có body** khi không có phiên. Đây là trạng thái
bình thường, không phải lỗi.

**Học ngoài app** (`OUTSIDE_STUDY`): app gọi `face-down` khi người dùng úp máy (`WAITING` hoặc `PAUSED` sang
`STUDYING`) và `pick-up` khi nhấc máy (`STUDYING` sang `PAUSED`). Gọi lặp khi đã ở đúng trạng thái trả lại
phiên hiện tại.

| Mã | Khi nào |
|---|---|
| 400 | Dữ liệu không hợp lệ (thiếu `activityType`, `tz` hoặc `month` sai dạng) |
| 404 | Phiên không tồn tại hoặc của người khác |
| 409 | Sai trạng thái: `face-down`/`pick-up` trên phiên không phải `OUTSIDE_STUDY`, hoặc chuyển trạng thái không hợp lệ |

---

#### 3.2.1. Mục tiêu học tập — `/study-goals`

| Method | Đường dẫn | Mục đích |
|---|---|---|
| GET | `/study-goals?date=yyyy-MM-dd&tz=` | Mục tiêu có hiệu lực của một ngày, kèm tiến độ |
| GET | `/study-goals/week?start=yyyy-MM-dd&tz=` | Tóm tắt 7 ngày từ `start` (để tô màu ô thứ) |
| POST | `/study-goals?tz=` | Tạo mục tiêu (`201`) |
| PUT | `/study-goals/{id}?tz=` | Sửa chỉ số của mục tiêu |
| DELETE | `/study-goals/{id}` | Xóa mục tiêu (`204`) |

`tz` là tên múi giờ IANA, mặc định `Asia/Ho_Chi_Minh`.

**Tạo mục tiêu** (`POST`)

```json
{
  "scope": "DAILY",
  "goalDate": "2026-11-20",
  "goalType": "FLASHCARD",
  "targetSeconds": 3600,
  "targetCount": 0,
  "repeatInDay": false
}
```

| Trường | Ý nghĩa |
|---|---|
| `scope` | `DAILY` (gắn một ngày, dùng `goalDate`) hoặc `WEEKLY` (lặp theo thứ, dùng `weekday`) |
| `weekday` | Chỉ với `WEEKLY`: 1 = thứ hai … 7 = chủ nhật |
| `goalType` | `OUTSIDE_STUDY`, `FLASHCARD`, `TEST`. `GROUP_STUDY` không đặt được mục tiêu |
| `targetSeconds` | 0–86 400 (tối đa 24 giờ) |
| `targetCount` | 0–10 000 |
| `repeatInDay` | Cờ lặp trong ngày |

Mỗi người dùng chỉ có một mục tiêu cho mỗi (ngày hoặc thứ, loại). Mục tiêu `DAILY`
ghi đè mục tiêu `WEEKLY` cùng loại trong ngày đó.

**Sửa** (`PUT`): gửi `targetSeconds`, `targetCount`, `repeatInDay`. Trường `null` giữ
nguyên giá trị cũ.

**Mục tiêu trả về** (`data` của `GET`/`POST`/`PUT`):

```json
{
  "id": 5,
  "scope": "DAILY",
  "goalDate": "2026-11-20",
  "weekday": null,
  "goalType": "FLASHCARD",
  "targetSeconds": 3600,
  "targetCount": 0,
  "repeatInDay": false,
  "progressSeconds": 1250
}
```

`progressSeconds` là tổng `total_active_seconds` của các phiên học `COMPLETED` cùng
loại trong ngày (tính theo `tz`).

**Tóm tắt tuần** (`GET /week`): mảng 7 phần tử `{ "date", "hasGoal", "targetSeconds" }`.

**Thống kê thời gian học** — `GET /study-sessions/statistics?month=yyyy-MM&date=yyyy-MM-dd&tz=Asia/Ho_Chi_Minh`

Cả ba tham số đều tùy chọn (mặc định: tháng hiện tại, hôm nay, múi giờ `Asia/Ho_Chi_Minh`). `date` chọn ngày để
xem chi tiết theo ngày và theo tuần (các trường `day*` và `week*` bên dưới). Server cộng các
đoạn học thật, cắt mốc ngày và giờ theo `tz`. Đoạn đang mở được chốt theo heartbeat cuối.

```json
{
  "month": "2026-11",
  "today": "2026-11-16",
  "todayTotalSeconds": 2400,
  "todayFlashcardSeconds": 1800,
  "todayTestSeconds": 600,
  "todayGroupStudySeconds": 0,
  "todayOutsideStudySeconds": 0,
  "monthTotalSeconds": 6000,
  "monthFlashcardSeconds": 1800,
  "monthTestSeconds": 600,
  "monthGroupStudySeconds": 3600,
  "monthOutsideStudySeconds": 0,
  "monthElapsedDays": 16,
  "monthActiveDays": 2,
  "monthHourSeconds": [0, 0, "... 24 phần tử, giây học rơi vào từng giờ 0..23 của tháng"],
  "last7DaysSeconds": [0, 0, "... 7 phần tử, từ 6 ngày trước đến hôm nay"],
  "zone": "Asia/Ho_Chi_Minh",
  "serverTime": "2026-11-16T14:00:00Z"
}
```

`tz` hoặc `month` sai định dạng trả 400.

#### 3.2.2. Lịch và sự kiện — `/schedule-events`

Id sự kiện là UUID do client sinh. Server lưu bản sao của lịch trong app, xóa mềm.

| Method | Đường dẫn | Mục đích |
|---|---|---|
| GET | `/schedule-events?from=&to=` | Sự kiện gốc có thể rơi vào khoảng `[from, to]` |
| PUT | `/schedule-events/{id}` | Tạo hoặc sửa (upsert) theo id |
| DELETE | `/schedule-events/{id}` | Xóa mềm (`204`) |
| POST | `/schedule-events/sync` | Đẩy hàng loạt sự kiện từ lịch thiết bị |

`from` và `to` là thời điểm ISO-8601 UTC, khoảng tối đa 92 ngày. Sự kiện lặp được trả
về một lần dưới dạng sự kiện gốc; app tự bung theo `recurrence`.

**Sự kiện** (body của `PUT`, và `data` của `GET`/`PUT`):

```json
{
  "title": "Ôn Giải tích",
  "note": "Chương 3",
  "startAt": "2026-11-20T01:00:00Z",
  "endAt": "2026-11-20T02:30:00Z",
  "colorKey": 2,
  "recurrence": "CUSTOM",
  "weekdays": [1, 3, 5],
  "customDates": ["2026-11-20", "2026-12-03"],
  "reminderMinutes": 15
}
```

Response thêm `id`, `source` (`APP`, `DEVICE`, `GOOGLE`), `externalId`, `updatedAt`.
`title` tối đa 200 ký tự, `note` tối đa 2000. `recurrence` là `NONE`, `DAILY`,
`WEEKLY` hoặc `CUSTOM`. `CUSTOM` cần ít nhất một trong hai: `customDates` (các ngày
cụ thể, `yyyy-MM-dd`, tối đa 400 ngày, server sắp tăng dần và bỏ trùng) hoặc
`weekdays` (1–7, kiểu cũ). Khi có `customDates`, sự kiện chỉ xảy ra đúng các ngày đó
và `weekdays` bị bỏ qua. Với kiểu khác `CUSTOM`, cả hai trường bị xoá.
Cần chạy `database/migrate_v11_schedule_custom_dates.sql` trước khi dùng `customDates`.

**Đồng bộ lịch thiết bị** (`POST /sync`, tối đa 500 sự kiện mỗi lần):

```json
{
  "events": [
    { "externalId": "device-123", "event": { "title": "...", "startAt": "...", "endAt": "..." } }
  ],
  "deletedExternalIds": ["device-77"]
}
```

Response: `{ "mappings": [{ "externalId": "device-123", "id": "<uuid>" }], "deleted": 1 }`.
`externalId` tối đa 128 ký tự; cùng `externalId` thì cập nhật chứ không tạo trùng.

Xuất/nhập `.ics` làm hoàn toàn trên máy trong app, server không có endpoint cho việc này.
Chưa có: đồng bộ Google Calendar, thông báo nhắc lịch.

#### 3.2.3. Flashcard — `/flashcards`

| Method | Đường dẫn | Mục đích |
|---|---|---|
| GET | `/flashcards/sets?q=&scope=&sort=&page=&size=` | Thư viện bộ thẻ |
| POST | `/flashcards/sets` | Tạo bộ kèm danh sách thẻ (`201`) |
| POST | `/flashcards/sets/import?filename=&name=` | Tạo bộ từ nội dung tệp (`201`) |
| GET | `/flashcards/sets/{id}` | Xem bộ kèm thẻ |
| PUT | `/flashcards/sets/{id}` | Sửa thông tin bộ |
| DELETE | `/flashcards/sets/{id}` | Xóa bộ (`204`) |
| POST | `/flashcards/sets/{id}/cards` | Thêm thẻ (`201`) |
| PUT | `/flashcards/cards/{id}` | Sửa thẻ |
| DELETE | `/flashcards/cards/{id}` | Xóa thẻ (`204`) |
| POST | `/flashcards/sets/{id}/results` | Ghi kết quả một lượt học (`201`) |
| GET | `/flashcards/sets/{id}/stats` | Thống kê của người gọi với bộ này |
| GET, POST | `/flashcards/folders` | Danh sách, tạo thư mục (`201`) |
| PUT, DELETE | `/flashcards/folders/{id}` | Đổi tên, xóa thư mục |

**Thư viện** (`GET /sets`)

| Tham số | Giá trị |
|---|---|
| `q` | Tìm theo tên hoặc mô tả, không phân biệt hoa thường, tối đa 100 ký tự |
| `scope` | `all` (bộ của mình và bộ `PUBLIC`, mặc định) hoặc `mine` |
| `sort` | `name_asc`, `name_desc`, `newest` (mặc định), `oldest` |
| `page`, `size` | `page` từ 0; `size` từ 1 đến 50 (mặc định 20) |

`data` có dạng `{ "items": [...], "total": 42, "page": 0, "size": 20 }`. Mỗi bộ trong
`items` có `cards` rỗng; xem `GET /sets/{id}` để lấy đủ thẻ.

**Tạo bộ** (`POST /sets`)

```json
{
  "name": "Từ vựng Unit 1",
  "description": "Tiếng Anh",
  "visibility": "PUBLIC",
  "folderId": null,
  "cards": [{ "term": "apple", "definition": "quả táo" }]
}
```

Mọi bộ thẻ đều công khai: `visibility` luôn là `PUBLIC` (mọi người xem và học được).
Trường này vẫn nhận trong body để tương thích với bản app cũ nhưng giá trị gửi lên
bị bỏ qua, kể cả khi sửa bộ (không thể chuyển về `PRIVATE`). Tên tối đa 200 ký tự, mỗi bộ tối đa 500 thẻ, `term` tối đa 500
ký tự, `definition` tối đa 2000. Bộ `PUBLIC` của người khác chỉ xem và ghi kết quả
học; sửa hoặc xóa bộ, thẻ đó trả `404`. Xóa thư mục không xóa bộ, các bộ bên trong
về trạng thái không thuộc thư mục nào.

Bộ trả về gồm `id`, `name`, `description`, `visibility`, `owner` (người gọi có sửa
được không), `folderId`, `cardCount`, `cards`, `createdAt`, `updatedAt`. Mỗi thẻ có
`id`, `term`, `definition`, `position`, `hasFrontImage`, `hasBackImage`.

**Nhập tệp** (`POST /sets/import`): gửi nội dung tệp thô trong body (không dùng
multipart), `filename` quyết định cách đọc, `name` là tên bộ (mặc định lấy tên tệp
bỏ đuôi). Tối đa 5 MB, 500 thẻ.

| Đuôi | Định dạng |
|---|---|
| `.txt`, `.md` | Mỗi dòng một thẻ `thuật ngữ - định nghĩa`. Bỏ dòng trống, dòng tiêu đề `#`, tiền tố gạch đầu dòng hoặc số thứ tự |
| `.csv` | Cột 1 là thuật ngữ, cột 2 là định nghĩa. Hỗ trợ dấu nháy kép, dòng tiêu đề, BOM; phân cách `,`, `;` hoặc tab |

`.xlsx` chưa được hỗ trợ (trả `400`). Lỗi định dạng nêu số dòng sai.

**Ghi kết quả** (`POST /sets/{id}/results`)

```json
{
  "masteredCardIds": [11, 12],
  "reviewCardIds": [13],
  "durationSeconds": 180,
  "studySessionId": null
}
```

Các thẻ phải thuộc bộ, một thẻ không được nằm ở cả hai danh sách, `durationSeconds`
từ 0 đến 7 ngày. `studySessionId` (nếu có) phải là phiên học của chính người gọi.
Tiến trình là của riêng từng người dùng, kể cả khi học bộ `PUBLIC`. Response:
`{ "id", "mastered", "review", "durationSeconds", "createdAt" }`.

**Thống kê** (`GET /sets/{id}/stats`): `cardCount`, `attempts`, `totalDurationSeconds`,
`masteredCards` và `reviewCards` (trạng thái hiện tại của từng thẻ), `lastMastered`,
`lastReview` (lượt gần nhất), `lastStudiedAt`.

**Ảnh minh họa** (mỗi thẻ có tối đa hai ảnh, `side` là `front` hoặc `back`)

| Method | Đường dẫn | Mục đích |
|---|---|---|
| PUT | `/flashcards/cards/{id}/images/{side}` | Đặt hoặc thay ảnh (`204`) |
| GET | `/flashcards/cards/{id}/images/{side}` | Tải ảnh (byte thô, không bọc `ApiResponse`) |
| DELETE | `/flashcards/cards/{id}/images/{side}` | Xóa ảnh (`204`) |

`PUT` gửi byte ảnh thô trong body (không dùng multipart). Chấp nhận JPEG, PNG, WebP,
tối đa 1 MB; server kiểm tra magic byte và bỏ qua `Content-Type` của client, ảnh sai
định dạng hoặc quá lớn trả `400`. Chỉ chủ bộ được `PUT` và `DELETE` (người khác nhận
`404`). Chủ bộ và người xem bộ `PUBLIC` được `GET`; thẻ chưa có ảnh trả `404`. `GET` trả
`Content-Type` đúng định dạng ảnh, `X-Content-Type-Options: nosniff` và
`Cache-Control: private, no-cache`. Mỗi thẻ trong response có thêm `hasFrontImage` và
`hasBackImage`. Xóa thẻ hoặc bộ cũng xóa ảnh. Proxy auth cho phép body tới 1 MB + 1 KB
ở đúng các đường dẫn này, các route khác vẫn giới hạn 256 KB.

Migration liên quan: `v10` tạo bảng `study.flashcard_images`.

---

### 3.3. Bài kiểm tra — Test Service (đi qua Auth Proxy)

Các endpoint Test được gọi qua cùng Base URL của ứng dụng. Auth Service chuyển tiếp request sang Test Service nội bộ và giữ nguyên Bearer token.

| Method | Endpoint | Quyền | Mô tả |
|---|---|---|---|
| GET | `/public/tests?q={keyword}&page=0&size=10` | Công khai | Tìm kiếm bài kiểm tra đã xuất bản |
| GET | `/public/tests/{testId}` | Công khai | Chi tiết bài kiểm tra |
| GET | `/public/tests/code/{code}` | Công khai | Tìm bài kiểm tra bằng mã chia sẻ |
| POST | `/tests` | Bearer | Tạo bài kiểm tra nháp |
| GET | `/tests/mine?status=DRAFT&page=0&size=10` | Bearer | Danh sách bài kiểm tra do mình tạo; bỏ `status` để lấy mọi trạng thái |
| GET | `/tests/{testId}` | Bearer | Chi tiết bài kiểm tra của chủ sở hữu |
| PATCH | `/tests/{testId}` | Bearer | Cập nhật bài kiểm tra nháp |
| DELETE | `/tests/{testId}` | Bearer | Xóa bài kiểm tra của mình (`204`) |
| POST | `/tests/{testId}/publish` | Bearer | Xuất bản bài kiểm tra |
| POST | `/tests/{testId}/questions` | Bearer | Thêm một câu hỏi |
| POST | `/tests/{testId}/questions/bulk` | Bearer | Tạo nhiều câu hỏi và đáp án trong một transaction |
| GET | `/tests/{testId}/questions` | Bearer | Lấy câu hỏi của bài do mình sở hữu |
| PATCH | `/tests/{testId}/questions/{questionId}` | Bearer | Sửa nội dung câu hỏi (`{ "content": "..." }`) |
| DELETE | `/tests/{testId}/questions/{questionId}` | Bearer | Xóa câu hỏi (`204`) |
| POST | `/tests/{testId}/questions/{questionId}/options` | Bearer | Thêm đáp án cho một câu hỏi |
| PATCH | `/tests/{testId}/questions/{questionId}/options/{optionId}` | Bearer | Sửa đáp án (`content`, `correct`) |
| DELETE | `/tests/{testId}/questions/{questionId}/options/{optionId}` | Bearer | Xóa đáp án (`204`) |
| POST | `/tests/{testId}/attempts` | Bearer | Bắt đầu hoặc tiếp tục lượt làm bài |
| PUT | `/attempts/{attemptId}/answer` | Bearer | Lưu hoặc đổi đáp án (`{ "questionId": 1, "selectedOptionId": 2 }`) |
| DELETE | `/attempts/{attemptId}/answer?questionId={id}` | Bearer | Bỏ chọn đáp án của một câu |
| POST | `/attempts/{attemptId}/submit` | Bearer | Nộp bài; lượt hết giờ được tự đóng với `TIME_EXPIRED` |
| GET | `/attempts/{attemptId}/result` | Bearer | Xem kết quả lượt đã nộp |
| GET | `/attempts/{attemptId}/review?filter=all` | Bearer | Xem lại câu trả lời; `filter` là `all`, `correct` hoặc `wrong` |
| GET | `/attempts/mine?page=0&size=10` | Bearer | Danh sách lượt đã hoàn thành của người dùng |

**Tạo bài** (`POST /tests`): `title` (tối đa 200 ký tự), `description` (tối đa 2000), `durationSeconds` (lớn hơn 0) là
bắt buộc; `shuffleQuestions`, `shuffleAnswers`, `showResults` là tùy chọn. `PATCH` chỉ gửi trường cần đổi.

#### Bulk create questions

`POST /tests/{testId}/questions/bulk` yêu cầu bài kiểm tra thuộc người dùng hiện tại và vẫn ở trạng thái có thể chỉnh sửa (DRAFT).

Body:

```json
{
  "questions": [
    {
      "content": "Câu hỏi thứ nhất?",
      "options": [
        { "content": "Đáp án A", "correct": true },
        { "content": "Đáp án B", "correct": false }
      ]
    }
  ]
}
```

Quy tắc: danh sách câu hỏi không được rỗng; nội dung mỗi câu hỏi/đáp án không được rỗng; mỗi câu có ít nhất 2 đáp án và đúng 1 đáp án đúng. Backend tự sinh thứ tự câu hỏi/đáp án. Toàn bộ request là một transaction: nếu bất kỳ câu hỏi nào không hợp lệ hoặc lưu thất bại, toàn bộ thay đổi bị rollback và `questionCount` không tăng.

#### Completed attempts

`GET /attempts/mine?page=0&size=10` chỉ trả các lượt có status `SUBMITTED`, bao gồm cả lượt người dùng nộp và lượt tự đóng do hết thời gian. Lượt `IN_PROGRESS` không xuất hiện. Mỗi phần tử có `attemptId`, `testId`, `title`, `correctCount`, `totalQuestions`, `submittedAt`.

Mọi response thành công của Test API dùng envelope `{ "success": true, "message": "...", "data": ... }`; lỗi dùng `success=false`, `data=null` và có thể kèm `errors` / `timestamp`.

> Lưu bài kiểm tra (saved tests) không có ở backend. Đánh dấu câu hỏi trong lúc làm bài chỉ xử lý trên app.

## 3.4. Nhóm học tập — Group Service (đi qua Auth Proxy)

Tạo nhóm, tham gia bằng mã, nhắn tin và gửi tệp. Mọi endpoint cần token. Auth chuyển tiếp `/groups/**` sang Group
service. Response dùng envelope ở mục 1.1; lỗi nghiệp vụ trả `400`, `403`, `404` hoặc `409` kèm `message` tiếng Việt (bảng bên dưới).
Body JSON tối đa 16 KB, riêng gửi tệp (`/messages/files`) tối đa 5 MB. Khác nhóm Test, các lệnh `DELETE` và `POST .../leave`
ở đây trả `200` kèm envelope (`data: null`), **không** phải `204`.

| Mã | message thường gặp |
|---|---|
| 403 | `Bạn chưa tham gia nhóm này` (không phải thành viên) / `Chỉ chủ nhóm mới có quyền này` |
| 404 | `Không tìm thấy nhóm` / `Bạn không ở trong nhóm này` / `Không tìm thấy tin nhắn` |

| Method | Đường dẫn | Mục đích |
|---|---|---|
| POST | `/groups` | Tạo nhóm (`201`) |
| GET | `/groups?mine=&q=` | Danh sách nhóm |
| GET | `/groups/{id}` | Chi tiết một nhóm |
| GET | `/groups/code/{code}` | Xem trước nhóm từ mã mời (chưa tham gia) |
| DELETE | `/groups/{id}` | Xóa nhóm (chỉ chủ nhóm) |
| POST | `/groups/{id}/join` | Tham gia bằng id |
| POST | `/groups/join-by-code` | Tham gia bằng mã mời |
| POST | `/groups/{id}/leave` | Rời nhóm |
| GET | `/groups/{id}/members` | Danh sách thành viên (chỉ thành viên) |
| GET | `/groups/{id}/blocks` | Danh sách người bị chặn (chỉ chủ nhóm) |
| POST | `/groups/{id}/blocks` | Chặn một người (chỉ chủ nhóm) |
| DELETE | `/groups/{id}/blocks/{userId}` | Bỏ chặn (chỉ chủ nhóm) |
| GET | `/groups/{id}/messages?after=` | Tin nhắn (chỉ thành viên) |
| POST | `/groups/{id}/messages` | Gửi tin văn bản (`201`) |
| POST | `/groups/{id}/messages/files?filename=&caption=` | Gửi tệp đính kèm (`201`) |
| DELETE | `/groups/{id}/messages/{messageId}` | Thu hồi tin của mình |
| GET | `/groups/{id}/messages/{messageId}/file` | Tải tệp đính kèm của một tin |
| POST | `/groups/devices` | Đăng ký token FCM của thiết bị |
| POST | `/groups/devices/unregister` | Gỡ token FCM (khi đăng xuất) |

**Tạo nhóm** — `POST /groups`

```json
{ "name": "Ôn thi cuối kỳ", "description": "Nhóm ôn Toán", "maxMembers": 30, "password": "abc123", "displayName": "An" }
```

Chỉ `name` bắt buộc (tối đa 100 ký tự). `description` tối đa 500 ký tự. `maxMembers` từ 2 đến 50, mặc định 50. `password` tối đa 50 ký tự, bỏ trống
nghĩa là nhóm mở. `displayName` là tên hiển thị trong nhóm. Người tạo thành chủ nhóm (`OWNER`).

**Nhóm trả về** (`GroupView`)

```json
{
  "id": 7, "code": "K3M9QX", "name": "Ôn thi cuối kỳ", "description": "Nhóm ôn Toán",
  "maxMembers": 30, "memberCount": 4, "hasPassword": true,
  "joined": true, "role": "OWNER", "createdAt": "2026-11-20T01:00:00Z", "blocked": false
}
```

- `code` (mã mời 6 ký tự, bỏ các ký tự dễ nhầm như `0/O`, `1/I`) **chỉ có với thành viên**. Người ngoài nhận `null`.
- `role` là `OWNER` hoặc `MEMBER`, `null` nếu chưa tham gia.
- `blocked = true` khi chủ nhóm đã chặn bạn (đúng ở màn chi tiết nhóm).
- `GET /groups`: mặc định trả tối đa 200 nhóm mới nhất đang mở; `mine=true` chỉ nhóm đã tham gia; `q` lọc theo tên, không phân biệt hoa thường.

**Tham gia** — `POST /groups/{id}/join` (body tùy chọn `{ "password", "displayName" }`) hoặc
`POST /groups/join-by-code` (`{ "code", "password", "displayName" }`, mã không phân biệt hoa thường).

| Mã | message |
|---|---|
| 403 | `Bạn đã bị chặn khỏi nhóm này` / `Mật khẩu nhóm không đúng` |
| 404 | `Không tìm thấy nhóm` / `Mã nhóm không đúng` |
| 409 | `Nhóm đã đầy` |

Đã là thành viên thì gọi lại vẫn trả `200` với nhóm hiện tại.

**Rời nhóm:** thành viên thường chỉ rời. Chủ nhóm rời thì **quyền chủ nhóm chuyển cho người vào sớm nhất**; nếu không còn
ai, nhóm bị xóa. **Xóa nhóm** xóa luôn tin nhắn, tệp, thành viên và danh sách chặn.

**Chặn:** `POST /groups/{id}/blocks` với `{ "userId": 12 }`. Người bị chặn bị đưa ra khỏi nhóm và không vào lại được, nếu
đang họp thì bị đá khỏi phòng. Không thể tự chặn mình (`400`).

**Tin nhắn**

- `GET /groups/{id}/messages` không có `after` trả **100 tin mới nhất** (cũ đến mới). Có `after={id tin cuối đã có}` trả các tin mới
  hơn (tối đa 100), dùng để polling. Hiện chưa có WebSocket: màn chat của app hỏi lại mỗi 3 giây khi đang mở (hiện tải lại 100 tin mới nhất; `after` dùng được để giảm tải).
- `POST /groups/{id}/messages` gửi `{ "content": "..." }`, tối đa 2000 ký tự, không được rỗng.
- Tin trả về (`MessageView`):

```json
{
  "id": 301, "senderUserId": 12, "senderName": "An", "content": "Chào cả nhóm",
  "createdAt": "2026-11-20T01:00:00Z", "mine": true, "deleted": false,
  "attachmentName": null, "attachmentType": null, "attachmentSize": null
}
```

- **Thu hồi** (`DELETE .../messages/{messageId}`) chỉ với tin của chính mình (`403` nếu của người khác). Nội dung và tệp bị xóa,
  `deleted` thành `true`, các máy khác thấy "đã thu hồi".

**Gửi tệp** — `POST /groups/{id}/messages/files?filename=bai-tap.pdf&caption=...`

Gửi **byte tệp** thẳng trong body (không multipart), `Content-Type` là kiểu tệp. Tối đa **5 MB**, không được rỗng. `caption`
tùy chọn, tối đa 300 ký tự. Tên tệp được làm sạch (bỏ đường dẫn, ký tự điều khiển và ký tự cấm). Quyền được kiểm tra **trước khi**
đọc body.

Chỉ ảnh `image/jpeg`, `image/png`, `image/gif`, `image/webp` giữ nguyên kiểu; mọi kiểu khác (HTML, SVG...) bị đổi thành
`application/octet-stream`. `GET .../file` (thành viên nào cũng tải được) trả tệp với `Content-Disposition: attachment` và `X-Content-Type-Options: nosniff`,
`404` `Không có tệp đính kèm` nếu tin không có tệp hoặc đã thu hồi. Lỗi gửi tệp: `Tệp rỗng`, `Tệp tối đa 5 MB`, `Chú thích tối đa 300 ký tự` (đều `400`).

**Thông báo đẩy (FCM):** sau khi đăng nhập, app gọi `POST /groups/devices` với `{ "token": "<fcm-token>" }` (tối đa 512 ký tự)
để nhận thông báo tin nhắn, thu hồi và bị chặn. Khi đăng xuất gọi `POST /groups/devices/unregister` với cùng token để máy này
không nhận thông báo của tài khoản cũ.

---

## 3.5. Phòng họp trực tuyến — Meeting Service (đi qua Auth Proxy)

Mỗi nhóm có một phòng họp LiveKit tên `group-{id}`. Chỉ **thành viên nhóm** mới vào được; Meeting hỏi Group service để kiểm tra
tư cách. Body JSON tối đa 16 KB. Mọi endpoint cần token.

| Method | Đường dẫn | Mục đích |
|---|---|---|
| POST | `/meetings/token` | Xin token vào phòng họp của nhóm |
| GET | `/meetings/rooms/{groupId}` | Ai đang ở trong phòng |

**Xin token** — `POST /meetings/token`

```json
{ "room": "group-7", "displayName": "An" }
```

`room` bắt buộc, **phải đúng dạng `group-<số>`** (`400` nếu khác). `displayName` tùy chọn, tối đa 100 ký tự. Response:

```json
{
  "success": true, "message": "OK",
  "data": { "url": "wss://livekit.example.com", "token": "<jwt>", "room": "group-7", "identity": "12" }
}
```

`identity` là id người dùng. App nối vào `url` bằng `token` qua SDK LiveKit. Token mặc định sống **2 giờ**, có quyền nói, nghe và
gửi dữ liệu. Không phải thành viên trả `403` `Bạn không phải thành viên của nhóm này`.

**Ai đang họp** — `GET /meetings/rooms/{groupId}`

```json
{ "success": true, "message": "OK", "data": { "count": 2, "userIds": [5, 12] } }
```

Số liệu có thể trễ vài giây. Chỉ thành viên nhóm xem được (`403` nếu không).

---

## 4. Nhóm API quản trị — `/admin`

Trang quản trị dùng **token riêng** (8 giờ), tách hoàn toàn khỏi token người dùng.
Token người dùng gọi vào `/admin/**` sẽ nhận `401` và ngược lại.

Giao diện web: **`https://studxy-api.finnvnoi.top/admin/`**

| # | Method | Đường dẫn | Mục đích |
|---|---|---|---|
| 17 | POST | `/admin/auth/login` | Đăng nhập quản trị |
| 18 | GET | `/admin/me` | Thông tin quản trị viên đang đăng nhập |
| 19 | GET | `/admin/stats` | Số liệu tổng quan cho dashboard |
| 20 | GET | `/admin/users` | Danh sách người dùng (tìm kiếm, lọc, phân trang) |
| 21 | GET | `/admin/users/{id}` | Chi tiết một người dùng |
| 22 | POST | `/admin/users/{id}/lock` | Khóa tài khoản |
| 23 | POST | `/admin/users/{id}/unlock` | Mở khóa tài khoản |
| 24 | POST | `/admin/users/{id}/sessions/revoke` | Đăng xuất khỏi mọi thiết bị |
| 25 | POST | `/admin/users/{id}/totp/reset` | Đặt lại TOTP |
| 26 | POST | `/admin/users/{id}/delete` | Xóa vĩnh viễn tài khoản |
| 27 | GET | `/admin/audit` | Nhật ký thao tác quản trị |

---

#### 17. `POST /admin/auth/login` — Đăng nhập quản trị

**Dùng để:** lấy admin token. Tài khoản quản trị lấy từ biến môi trường
`ADMIN_USERNAME` / `ADMIN_PASSWORD` trên server, **không** nằm trong database.

**Request**

```json
{ "username": "admin", "password": "mat-khau-quan-tri" }
```

**Response `200`**

```json
{
  "success": true,
  "message": "Đăng nhập thành công",
  "data": {
    "username": "admin",
    "accessToken": "eyJhbGciOiJIUzI1NiIs...",
    "tokenType": "Bearer",
    "expiresInSeconds": 28800
  }
}
```

| Mã | message |
|---|---|
| 401 | `Tên đăng nhập hoặc mật khẩu không chính xác` |
| 429 | `Bạn đã nhập sai quá nhiều lần. Vui lòng thử lại sau vài phút.` |
| 503 | `Chưa cấu hình tài khoản quản trị trên máy chủ` |

> Sai 5 lần trong 5 phút sẽ bị chặn theo cặp (tên đăng nhập + IP).

---

#### 18. `GET /admin/me` — Thông tin quản trị viên

```json
{
  "success": true,
  "message": "Thông tin quản trị viên",
  "data": { "username": "admin", "role": "ROLE_ADMIN", "tokenType": "Bearer" }
}
```

---

#### 19. `GET /admin/stats` — Số liệu tổng quan

**Dùng để:** vẽ 6 thẻ số liệu trên dashboard.

```json
{
  "success": true,
  "message": "Số liệu tổng quan",
  "data": {
    "totalUsers": 128,
    "verifiedUsers": 96,
    "unverifiedUsers": 32,
    "lockedUsers": 4,
    "totpEnabledUsers": 96,
    "activeSessions": 51,
    "newUsersLast7Days": 9,
    "newUsersLast30Days": 27
  }
}
```

---

#### 20. `GET /admin/users` — Danh sách người dùng

**Dùng để:** bảng người dùng có tìm kiếm, lọc trạng thái, sắp xếp, phân trang.

**Query params**

| Tên | Mặc định | Ý nghĩa |
|---|---|---|
| `q` | (rỗng) | Tìm gần đúng theo số điện thoại, họ hoặc tên |
| `status` | `all` | `all` / `verified` / `unverified` / `totp` / `locked` |
| `page` | `0` | Trang, bắt đầu từ 0 |
| `size` | `20` | Số dòng mỗi trang (tối đa 100) |
| `sort` | `createdAt,desc` | `createdAt` / `phoneNumber` / `name` / `id` + `,asc` hoặc `,desc` |

**Ví dụ**

```
GET /api/v1/admin/users?q=0901&status=verified&page=0&size=20&sort=createdAt,desc
```

**Response `200`**

```json
{
  "success": true,
  "message": "Danh sách người dùng",
  "data": {
    "content": [
      {
        "id": 12,
        "phoneNumber": "0901234567",
        "firstName": "An",
        "lastName": "Nguyễn",
        "fullName": "Nguyễn An",
        "phoneVerified": true,
        "totpEnabled": true,
        "locked": false,
        "createdAt": "2026-11-01T09:12:00Z",
        "lastLoginAt": "2026-11-08T00:40:12Z",
        "activeSessions": 2
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 128,
    "totalPages": 7,
    "hasNext": true,
    "hasPrevious": false
  }
}
```

---

#### 21. `GET /admin/users/{id}` — Chi tiết người dùng

**Dùng để:** mở panel chi tiết trước khi thao tác (khóa, thu hồi phiên, xóa...).

```json
{
  "success": true,
  "message": "Chi tiết người dùng",
  "data": {
    "id": 12,
    "phoneNumber": "0901234567",
    "firstName": "An",
    "lastName": "Nguyễn",
    "fullName": "Nguyễn An",
    "phoneVerified": true,
    "totpEnabled": true,
    "totpConfirmedAt": "2026-11-01T09:15:00Z",
    "locked": false,
    "lockedAt": null,
    "lockedReason": null,
    "createdAt": "2026-11-01T09:12:00Z",
    "lastLoginAt": "2026-11-08T00:40:12Z",
    "activeSessions": 2,
    "recoveryCodesLeft": 8,
    "auditEntries": 1
  }
}
```

| Mã | message |
|---|---|
| 404 | `Không tìm thấy người dùng` |

---

#### 22. `POST /admin/users/{id}/lock` — Khóa tài khoản

**Dùng để:** chặn đăng nhập mà **không** xóa dữ liệu. Đồng thời thu hồi mọi phiên
đang hoạt động (người dùng bị đăng xuất ngay).

**Request** (body có thể bỏ trống)

```json
{ "reason": "Vi phạm điều khoản sử dụng" }
```

**Response `200`**

```json
{
  "success": true,
  "message": "Đã khóa tài khoản",
  "data": {
    "message": "Đã khóa tài khoản 0901234567",
    "userId": 12,
    "action": "USER_LOCKED"
  }
}
```

---

#### 23. `POST /admin/users/{id}/unlock` — Mở khóa

Không cần body. Người dùng có thể đăng nhập lại ngay.

```json
{
  "success": true,
  "message": "Đã mở khóa tài khoản",
  "data": {
    "message": "Đã mở khóa tài khoản 0901234567",
    "userId": 12,
    "action": "USER_UNLOCKED"
  }
}
```

---

#### 24. `POST /admin/users/{id}/sessions/revoke` — Thu hồi phiên

**Dùng để:** đăng xuất người dùng khỏi **mọi thiết bị**. Hữu ích khi nghi ngờ
tài khoản bị lộ. Access token cũ mất hiệu lực ngay lập tức.

```json
{
  "success": true,
  "message": "Đã thu hồi phiên đăng nhập",
  "data": {
    "message": "Đã thu hồi 2 phiên đăng nhập",
    "userId": 12,
    "action": "SESSIONS_REVOKED"
  }
}
```

---

#### 25. `POST /admin/users/{id}/totp/reset` — Đặt lại TOTP

**Dùng để:** xử lý trường hợp người dùng mất điện thoại và hết mã khôi phục.
Xóa secret TOTP hiện tại và **toàn bộ mã khôi phục**. Người dùng phải gọi
`/auth/totp/setup` rồi `/auth/totp/confirm` để thiết lập lại.

```json
{
  "success": true,
  "message": "Đã đặt lại TOTP",
  "data": {
    "message": "Đã đặt lại TOTP. Người dùng cần thiết lập lại trên ứng dụng.",
    "userId": 12,
    "action": "TOTP_RESET"
  }
}
```

---

#### 26. `POST /admin/users/{id}/delete` — Xóa vĩnh viễn

**Dùng để:** xóa hẳn tài khoản khỏi hệ thống. Bắt buộc nhập lại **đúng** số điện
thoại của tài khoản để tránh bấm nhầm.

**Request**

```json
{ "confirmPhoneNumber": "0901234567" }
```

**Response `200`**

```json
{
  "success": true,
  "message": "Đã xóa tài khoản",
  "data": {
    "message": "Đã xóa vĩnh viễn tài khoản 0901234567",
    "userId": 12,
    "action": "USER_DELETED"
  }
}
```

| Mã | message |
|---|---|
| 400 | `Số điện thoại xác nhận không khớp` |

---

#### 27. `GET /admin/audit` — Nhật ký thao tác

**Dùng để:** biết ai đã làm gì, khi nào. Chỉ ghi thêm, không sửa/xóa.

**Query params:** `page` (mặc định 0), `size` (mặc định 20).

```json
{
  "success": true,
  "message": "Nhật ký thao tác quản trị",
  "data": {
    "content": [
      {
        "id": 41,
        "adminUsername": "admin",
        "action": "USER_LOCKED",
        "actionLabel": "Khóa tài khoản",
        "targetUserId": 12,
        "targetPhone": "0901234567",
        "detail": "Vi phạm điều khoản sử dụng",
        "createdAt": "2026-11-08T01:10:00Z"
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "hasNext": false,
    "hasPrevious": false
  }
}
```

Các giá trị `action`:

| action | actionLabel |
|---|---|
| `USER_LOCKED` | Khóa tài khoản |
| `USER_UNLOCKED` | Mở khóa tài khoản |
| `SESSIONS_REVOKED` | Thu hồi phiên đăng nhập |
| `TOTP_RESET` | Đặt lại TOTP |
| `USER_DELETED` | Xóa tài khoản |

---

### 4.1. API quản trị nội dung và thống kê

Cùng token quản trị như trên. Tác giả (`userId` / `ownerUserId`) để `null` hoặc bỏ trống nghĩa là
**"StudyY Official"** (lưu `id = 0`). Admin sửa/xóa được nội dung của mọi tác giả.

| Method | Đường dẫn | Mục đích |
|---|---|---|
| GET | `/admin/overview` | Số liệu và dữ liệu biểu đồ cho màn Tổng quan |
| GET | `/admin/flashcard-sets?q=&page=&size=` | Danh sách bộ flashcard |
| GET | `/admin/flashcard-sets/{id}` | Chi tiết bộ và các thẻ |
| POST | `/admin/flashcard-sets` | Tạo bộ (có thể kèm `cards` với `frontImage`/`backImage` là URL) |
| POST | `/admin/flashcard-sets/import-preview?filename=` | Đọc tệp `.txt/.md/.csv` (body là byte tệp), chưa lưu |
| PUT / DELETE | `/admin/flashcard-sets/{id}` | Sửa / xóa bộ |
| POST | `/admin/flashcard-sets/{id}/cards` | Thêm một thẻ |
| POST | `/admin/flashcard-sets/{id}/cards/bulk` | Thêm nhiều thẻ một lần (tất cả hoặc không) |
| PUT / DELETE | `/admin/flashcard-sets/{id}/cards/{cardId}` | Sửa / xóa thẻ |
| GET / PUT / DELETE | `/admin/flashcard-sets/{id}/cards/{cardId}/image/{side}` | Xem / thay (body là byte ảnh) / xóa ảnh, `side` = `front`\|`back` |
| POST | `/admin/flashcard-sets/{id}/cards/{cardId}/image/{side}/url` | Lấy ảnh từ URL `{ "url": "https://..." }` |
| GET / POST | `/admin/tests` | Danh sách / tạo đề |
| GET / PUT / DELETE | `/admin/tests/{id}` | Chi tiết / sửa / xóa đề |
| POST | `/admin/tests/import-preview?filename=` | Đọc tệp `.csv/.tsv/.txt/.xlsx/.docx/.pdf`, trả câu hỏi để xem trước |
| POST | `/admin/tests/{id}/questions/bulk` | Thêm nhiều câu hỏi một lần |
| POST / PUT / DELETE | `/admin/tests/{id}/questions[/{questionId}]` | Thêm / sửa / xóa một câu hỏi |
| GET / POST | `/admin/groups` | Danh sách / tạo nhóm |
| GET / PUT / DELETE | `/admin/groups/{id}` | Chi tiết / sửa / xóa nhóm |
| DELETE | `/admin/groups/{id}/members/{userId}` | Xóa thành viên |
| DELETE | `/admin/groups/{id}/blocks/{userId}` | Bỏ chặn |

Ảnh được server tải về, tự cắt vuông chính giữa, giới hạn cạnh 1024 px và nén JPEG ≤ 900 KB; chỉ nhận
`http/https`, từ chối địa chỉ nội bộ (chống SSRF), tối đa 10 MB và 20 giây. Giới hạn kích thước tệp nhập: flashcard 5 MB, đề 10 MB.

## 5. Ví dụ gọi API bằng curl

```bash
BASE=https://studxy-api.finnvnoi.top/api/v1

# Đăng ký
curl -X POST "$BASE/auth/register" \
  -H 'Content-Type: application/json' \
  -d '{"lastName":"Nguyễn","firstName":"An","phoneNumber":"0901234567",
       "email":"an.nguyen@example.com",
       "password":"MatKhau123","confirmPassword":"MatKhau123","acceptedTerms":true}'

# Đăng nhập bằng số điện thoại
curl -X POST "$BASE/auth/login" \
  -H 'Content-Type: application/json' \
  -d '{"phoneNumber":"0901234567","password":"MatKhau123"}'

# Đăng nhập bằng email
curl -X POST "$BASE/auth/login" \
  -H 'Content-Type: application/json' \
  -d '{"email":"an.nguyen@example.com","password":"MatKhau123"}'

# Đăng nhập bằng Google: đổi ID token lấy phiên StudyY
curl -X POST "$BASE/auth/oauth/google" \
  -H 'Content-Type: application/json' \
  -d '{"idToken":"<google-id-token>"}'

# Tài khoản Google mới: liên kết số điện thoại (linkToken lấy từ bước trên)
curl -X POST "$BASE/auth/oauth/google/phone" \
  -H 'Content-Type: application/json' \
  -d '{"linkToken":"<link-token>","phoneNumber":"0901234567",
       "lastName":"Nguyễn","firstName":"An"}'

# Kích hoạt bằng mã TOTP vừa quét
curl -X POST "$BASE/auth/oauth/google/phone/confirm" \
  -H 'Content-Type: application/json' \
  -d '{"linkToken":"<link-token>","code":"123456"}'

# Gọi API cần token
curl "$BASE/auth/me" -H "Authorization: Bearer $ACCESS_TOKEN"

# Đăng nhập quản trị
curl -X POST "$BASE/admin/auth/login" \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"..."}'

# Danh sách người dùng (admin)
curl "$BASE/admin/users?q=090&status=all&page=0&size=20" \
  -H "Authorization: Bearer $ADMIN_TOKEN"
```

---

## 6. Những gì **chưa** có trong API

| Tính năng | Trạng thái |
|---|---|
| Đăng nhập bằng Google | **Đã có** (Flow A — ID token qua Credential Manager). Xem mục 2.5. |
| Đăng nhập bằng email | **Đã có** — `POST /auth/login` nhận `email` hoặc `phoneNumber`. |
| Gửi SMS/email OTP | Đã loại bỏ — thay bằng TOTP. |
| Xác minh địa chỉ email | **Chưa có** — email chỉ dùng để đăng nhập/hiển thị, không xác minh qua SMTP. |
| Đăng nhập bằng mật khẩu một lần | Chưa có. |
| Sửa email | **Chưa có** — `email` nhập lúc đăng ký và không sửa được. Họ tên, số điện thoại và ảnh đại diện **đã có** (mục 3.1.2). |
| Tin nhắn nhóm realtime (WebSocket) | **Chưa có** — app hỏi lại mỗi 3 giây khi mở màn chat. |
| Lưu bài kiểm tra để làm sau (saved tests) | **Chưa có** ở backend. (Đánh dấu câu hỏi trong lúc làm bài chỉ xử lý trên app.) |
| Bản đồ và địa điểm | **Chưa có.** (Lịch học đồng bộ với lịch trên máy ở phía app, không qua backend.) |
| Phân quyền nhiều mức quản trị | Chưa có; hiện chỉ một vai trò `ROLE_ADMIN`. |

---

## 7. Ghi chú khi tích hợp app Android

1. **Lưu token an toàn**: access token trong bộ nhớ, refresh token trong
   `EncryptedSharedPreferences`, không ghi vào log.
2. **Tự động refresh**: khi nhận `401`, gọi `/auth/refresh` một lần rồi thử lại
   request cũ. Nếu refresh cũng `401` → chuyển về màn hình đăng nhập.
3. **Xử lý 403 khi đăng nhập**: phân biệt `Số điện thoại chưa được xác minh`
   (chuyển sang màn nhập TOTP) và `Tài khoản đã bị khóa` (hiển thị thông báo).
4. **Mã khôi phục**: chỉ trả về một lần ở `/auth/totp/confirm`; phải cho người
   dùng sao chép/lưu trước khi rời màn hình.
5. **Đồng hồ thiết bị**: mã TOTP phụ thuộc giờ hệ thống. Nếu mã luôn sai, kiểm tra
   chế độ "giờ tự động" trên điện thoại.
6. **Đăng nhập Google**: dùng `data.onboardingRequired` để quyết định, **không** dựa
   vào việc `session` có tồn tại hay không. Khi `onboardingRequired = true`, app
   chưa có phiên và chỉ được giữ `linkToken` (15 phút) để hoàn tất 2 bước còn lại.
7. **Hủy chọn tài khoản Google**: `GetCredentialCancellationException` là thao tác
   bình thường của người dùng, không hiển thị thông báo lỗi.
