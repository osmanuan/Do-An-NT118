# StudyY Backend Structure

**Project:** StudyY – Ứng dụng hỗ trợ học tập nhóm  
**Architecture direction:** Multi Spring Boot Services (coarse-grained by domain)  
**Status:** Đã triển khai sáu service; các mục ghi "đề xuất" là phần chưa làm
**Updated:** 2026-12-12

---

## 1. Mục tiêu kiến trúc

Backend StudyY được định hướng tách thành nhiều Spring Boot application độc lập theo **domain nghiệp vụ lớn** thay vì gom toàn bộ chức năng vào một Spring Boot monolith.

Mục tiêu:

- dễ debug theo từng domain;
- giảm mức độ phụ thuộc giữa các nhóm chức năng;
- mỗi service có trách nhiệm rõ ràng;
- dễ mở rộng các tính năng realtime, học tập, thống kê;
- có thể phát triển và test từng phần độc lập;
- không tách quá nhỏ thành một service cho mỗi API.

Nguyên tắc chính:

> Tách theo domain lớn, không tách theo từng endpoint/API nhỏ.

---

## 2. Tổng quan kiến trúc ban đầu (định hướng)

Sơ đồ dưới là định hướng ban đầu. Cấu trúc đang chạy thật nằm ở mục 3; chỉ Authentication còn đúng như vẽ, các domain còn lại đã được gộp hoặc tách khác đi.

```text
Do-An-NT118/
│
├── app/
│   └── StudyY/
│
├── backend/
│   │
│   ├── gateway/
│   │   └── gateway_backend/
│   │
│   ├── Authentication/
│   │   └── authentication_backend/
│   │
│   ├── Study/
│   │   └── study_backend/
│   │
│   ├── Learning/
│   │   └── learning_backend/
│   │
│   ├── Collaboration/
│   │   └── collaboration_backend/
│   │
│   ├── Planning/
│   │   └── planning_backend/
│   │
│   ├── Notification/
│   │   └── notification_backend/
│   │
│   ├── Statistics/
│   │   └── statistics_backend/
│   │
│   └── Location/                  # optional, chỉ tạo khi backend thật sự cần xử lý GMapsAPI
│       └── location_backend/
│
├── docs/
│   ├── STRUCTURE.md
│   └── StudyY_Study_Time_Tracking_Concept_Report_2026-11-08.md
│
├── PHASE.md
└── README.md
```

Không cần tạo tất cả service ngay từ đầu. Đến nay `Study` thành `Time` + `Flashcard`, `Learning` thành `Test` + `Flashcard`, `Collaboration` thành `Group` + `Meeting`; `gateway`, `Planning`, `Notification`, `Statistics`, `Location` chưa tách (xem mục 4).

---

## 3. Giai đoạn hiện tại

Hiện tại có sáu Spring Boot application chạy riêng, cùng dùng một PostgreSQL (`studyy_dtb`, mỗi service một schema) và một base URL qua Authentication:

```text
backend/
│
├── Authentication/
│   └── authentication_backend/      :8081  (cổng vào duy nhất, proxy sang các service dưới)
│
├── Time/
│   └── outside_study+summary_time/  :8082  (schema study)
│
├── Test/
│   └── test_backend/                :8083  (schema test)
│
├── Flashcard/
│   └── flashcard_backend/           :8084  (schema study, tách từ Time)
│
├── Meeting/
│   └── meeting_backend/             :8085  (token phòng họp LiveKit)
│
└── Group/
    └── group_backend/               :8086  (schema grp: nhóm, tin nhắn, thiết bị FCM)
```

Thư mục `backend/Study/` không còn. Phần tính giờ học nằm ở `Time/`, phần flashcard nằm ở `Flashcard/`.

### `authentication_backend`

Đã có và tiếp tục chịu trách nhiệm:

```text
UserAPI
Authentication
JWT
Refresh Token
OTP
Password
Profile
Auth Session
Logout / Revoke Session
Delete Account
```

### `outside_study+summary_time` (package `com.studyy.study`)

Đã có, chịu trách nhiệm tính giờ học, mục tiêu và lịch:

```text
StudySessionAPI
StudyActionAPI
StudyGoalAPI
Outside Study
Study Time Tracking
Study Session Segment
Daily Study Time
ScheduleEvent
```

### `flashcard_backend` (package `com.studyy.flashcard`)

Đã tách khỏi Time. Cổng mặc định 8084. Chỉ phụ thuộc Authentication (`app.auth.*`, `app.jwt.*`), không đọc bảng phiên học của Time. `studySessionId` trong kết quả học chỉ được lưu, không còn kiểm tra tồn tại.

### `test_backend`

Cổng 8083, schema `test`. Authentication chuyển tiếp `/api/v1/tests/**`, `/attempts/**`; có `deploy/` và đang chạy trên VPS.

Mở rộng thêm service khác khi các service trên chạy ổn định.

---

## 4. Service boundaries

### 4.1. Identity / Authentication Service

Thư mục hiện tại:

```text
backend/Authentication/authentication_backend/
```

Trách nhiệm:

```text
UserAPI
├── Register
├── Login
├── Refresh Token
├── Logout
├── OTP
├── Forgot Password
├── Reset Password
├── Change Password
├── User Profile
└── Delete Account
```

Service này là nơi duy nhất chịu trách nhiệm xác thực danh tính người dùng.

Ví dụ port local:

```text
localhost:8081
```

---

### 4.2. Time Service (đã có, cổng 8082)

Thư mục: `backend/Time/outside_study+summary_time/`. Đã triển khai các nhóm API bên dưới (chi tiết endpoint ở `docs/API.md` mục 3.2). Các tên con trong sơ đồ là thiết kế ban đầu; thực tế phiên học dùng `start`, `end`, `heartbeat`, `face-down`, `pick-up` và `statistics`, không có `pause`/`resume`/`restore`/`sync` riêng.

Trách nhiệm:

```text
StudySessionAPI
├── Start session
├── Pause session
├── Resume session
├── End session
├── Restore session
└── Sync session

StudyActionAPI
├── STUDYING
├── PAUSED
├── OFFLINE
├── Heartbeat
└── Study activity state

StudyGoalAPI
├── Daily study goal
├── Study time progress
└── Goal cycle

Outside Study
├── WAITING_FOR_FACE_DOWN
├── STUDYING
├── PAUSED
├── COMPLETED
└── Study session segments
```

Ví dụ port local:

```text
localhost:8082
```

---

### 4.3. Flashcard và Test (đã tách riêng)

Thiết kế ban đầu gộp thành một Learning Service. Thực tế đã tách thành hai service:

```text
backend/Flashcard/flashcard_backend/   :8084
backend/Test/test_backend/             :8083
```

Nội dung hai domain:

```text
FlashCardAPI
├── Flashcard set
├── Flashcard
├── Folder
├── Import TXT / MD / CSV / XLSX
├── Card image
├── Review progress
└── Search / Sort

TestAPI
├── Test set
├── Question
├── Answer
├── Submit
├── Result
├── Review
└── Retry
```

Lý do tách: hai nhóm làm việc độc lập, deploy riêng, và Test không phụ thuộc dữ liệu Flashcard ở v1.

---

### 4.3.1. Meeting Service (đã có, cổng 8085)

Thư mục `backend/Meeting/meeting_backend` đã có code và `deploy/`. Quy mô nhỏ (khoảng 2 đến 6 người mỗi phòng):

```text
Android (livekit-android SDK)
   │  1. POST /api/v1/meetings/token   { "room": "group-<id>" }   (Bearer token)
   ▼
Authentication :8081 ──proxy──▶ Meeting :8085   (hỏi Group :8086 xem có phải thành viên, rồi ký token)
   │  2. trả { url, token, room, identity }
   ▼
Android ══ WebRTC (wss + UDP) ══▶ LiveKit server trên VPS
```

- **Media:** LiveKit self-host (một binary hoặc Docker) trên VPS. SFU lo audio, video, chia sẻ màn hình, chất lượng mạng.
- **Meeting Service:** Spring Boot nhỏ. Không tạo phòng riêng: mỗi nhóm có sẵn phòng `group-<id>`. Kiểm tra tư cách thành viên qua Group, ký token LiveKit (JWT bằng API key/secret). Không xử lý media.
- **Cổng cần mở trên VPS:** `443` (wss, qua Caddy), `7881/tcp`, và một dải UDP hẹp (ví dụ `50000-50100`). UDP phải trỏ thẳng vào IP VPS, không đi qua proxy Cloudflare.
- **Dữ liệu:** phòng học do Group quản lý (schema `grp`); Meeting chỉ ký token LiveKit. Danh sách người tham gia lấy từ LiveKit.

Phương án đã loại: mesh P2P tự viết signaling (tốn băng thông thiết bị, cần TURN, khó ổn định quá 3 người) và nhúng Jitsi (không khớp giao diện app).

### 4.4. Collaboration Service → đã thành Group (:8086) và Meeting (:8085)

Thư mục thực tế: `backend/Group/group_backend/` (schema `grp`: nhóm, thành viên, chặn, tin nhắn, tệp, thiết bị FCM) và `backend/Meeting/meeting_backend/`. Endpoint ở `docs/API.md` mục 3.4 và 3.5.

Đã làm: tạo, tham gia (mã mời, mật khẩu), rời, chủ nhóm chuyển quyền, chặn, tin nhắn văn bản, tệp đính kèm, thu hồi, thông báo đẩy FCM, họp LiveKit. Chưa làm: trả lời tin, sửa tin, trạng thái đã nhận/đã đọc, realtime bằng WebSocket (màn chat hỏi lại mỗi 3 giây). Thiết kế ban đầu:

```text
GroupAPI
├── Create group
├── Join / Leave
├── Roles
├── Members
├── Blacklist
└── Group settings

MessageAPI
├── Send message
├── Reply
├── Edit
├── Soft delete / Recall
├── Attachment
├── SENT / DELIVERED / READ
└── Realtime event

RoomCallingAPI
├── Signaling
├── Join / Leave call
├── Camera / Microphone
├── Screen sharing
├── Network state
└── WebRTC / SFU integration
```

Nhóm này có đặc trưng realtime và state synchronization khác hẳn các API CRUD thông thường.

Cổng thực tế: Group `8086`, Meeting `8085` (cổng `8084` thuộc Flashcard).

---

### 4.5. Planning Service

> Chưa tách. Lịch (`/schedule-events`) hiện nằm trong Time.

Đề xuất:

```text
backend/Planning/planning_backend/
```

Trách nhiệm:

```text
ScheduleAPI
├── Calendar events
├── Repeated events
├── Import ICS
├── Export ICS
├── Update event
└── Delete event
```

Ví dụ port:

```text
localhost:8085
```

---

### 4.6. Notification Service

> Chưa tách. Thông báo nhóm gửi bằng FCM từ Group; nhắc lịch học tạo cục bộ trong app; payload FCM chuẩn ở `docs/notification.md`.

Đề xuất:

```text
backend/Notification/notification_backend/
```

Trách nhiệm:

```text
NotifyAPI
├── Schedule reminder
├── Group notification
├── Message notification
├── Call notification
├── Activity change
├── Flashcard progress reminder
└── Firebase Cloud Messaging
```

Notification Service nhận event từ các domain khác thay vì tự sở hữu business logic của các domain đó.

Ví dụ port:

```text
localhost:8086
```

---

### 4.7. Statistics Service

> Chưa tách. Thống kê thời gian học (`/study-sessions/statistics`) hiện nằm trong Time.

Đề xuất:

```text
backend/Statistics/statistics_backend/
```

Trách nhiệm:

```text
StatisticAPI
├── Daily study time
├── Weekly / monthly comparison
├── Feature usage time
├── Group / system comparison
├── Flashcard statistics
├── Test statistics
└── Ranking
```

Statistics là service tổng hợp, phụ thuộc dữ liệu sinh ra từ nhiều domain:

```text
Study
Learning
Collaboration
```

Không nên để Statistics trở thành nơi trực tiếp sửa dữ liệu nguồn.

Ví dụ port:

```text
localhost:8087
```

---

### 4.8. Location Service – optional

> Chưa làm.

Bản CSV của đặc tả có `GMapsAPI`, trong khi bản XLSX hiện tại có khác biệt về danh sách domain.

Vì Google Maps phần lớn được xử lý qua:

```text
Maps SDK for Android
Places API
Maps URL / Deep Link
GPS
```

nên chưa cần tạo `location_backend` ngay.

Chỉ tạo service này nếu backend thực sự cần:
- proxy Places API;
- cache địa điểm;
- lưu favorite/location history;
- áp dụng quota/rate limit;
- xử lý dữ liệu địa điểm dùng chung cho nhiều client.

---

## 5. API Gateway

Khi số service tăng lên, Android không nên biết từng port riêng.

**Thực tế:** chưa có gateway riêng. Authentication (`:8081`) đóng vai cổng vào và proxy sang các service, tiền tố `/api/v1` giữ nguyên. Bảng định tuyến thật nằm ở `docs/API.md` mục 1. Sơ đồ dưới là đề xuất ban đầu, chỉ giữ để tham khảo; các đường `rooms`, `schedules`, `notifications`, `statistics` và `messages` riêng không tồn tại.

```text
Android
   │
   ▼
API Gateway :8080
   │
   ├── /api/v1/auth/**              → Authentication :8081
   ├── /api/v1/users/**             → Authentication :8081
   ├── /api/v1/study-sessions/**    → Time :8082
   ├── /api/v1/study-actions/**     → Time :8082
   ├── /api/v1/study-goals/**       → Time :8082
   ├── /api/v1/schedule-events/**   → Time :8082
   ├── /api/v1/tests/**             → Test :8083
   ├── /api/v1/attempts/**          → Test :8083
   ├── /api/v1/public/tests/**      → Test :8083
   ├── /api/v1/flashcards/**        → Flashcard :8084
   ├── /api/v1/meetings/**          → Meeting :8085
   ├── /api/v1/groups/**            → Group :8086      (nhóm, mã mời, tin nhắn; backend/Group)
   ├── /api/v1/messages/**          → (gộp vào /groups/{id}/messages)
   ├── /api/v1/rooms/**             → Collaboration :8084
   ├── /api/v1/schedules/**         → Planning :8085
   ├── /api/v1/notifications/**     → Notification :8088
   └── /api/v1/statistics/**        → Statistics :8087
```

Android chỉ cấu hình một base URL:

```text
http://server:8080
```

Gateway riêng chưa cần: Authentication đã làm việc này cho sáu service.

---

## 6. Authentication giữa các service

Chỉ Authentication Service thực hiện:

```text
Register
Login
Refresh
Logout
OTP
Password
```

Luồng:

```text
Android
   │
   │ POST /auth/login
   ▼
Authentication Service
   │
   │ trả access JWT
   ▼
Android
   │
   │ Authorization: Bearer <JWT>
   ▼
API Gateway / Domain Service
```

Domain service không được xử lý password.

Ví dụ Study Service:

```text
JWT
 │
 ├── sub = userId
 └── sid = authSessionId
```

Study Service dùng `sub` để biết người dùng hiện tại.

Không sử dụng:

```text
study_sessions.auth_session_id
```

Study session thuộc về user, không thuộc về phiên đăng nhập.

---

## 7. User identity giữa các service

Quan hệ logic:

```text
Authentication Service
        │
        │ xác nhận danh tính
        ▼
     userId = 8
        │
        ├──────── Study Service
        ├──────── Learning Service
        ├──────── Collaboration Service
        └──────── Planning Service
```

Các service chỉ cần biết identifier của user.

Không cần truy cập:
- password hash;
- refresh token;
- OTP;
- auth session internals.

---

## 8. Database ownership

Có thể tiếp tục dùng **một PostgreSQL server** để đơn giản hóa deploy, nhưng mỗi service phải sở hữu schema/tables của mình.

Ví dụ:

```text
PostgreSQL
│
├── identity
│   ├── users
│   ├── auth_sessions
│   ├── refresh_tokens
│   └── otp_verifications
│
├── study
│   ├── study_sessions
│   ├── study_session_segments
│   └── study_goals
│
├── learning
│   ├── flashcard_folders
│   ├── flashcard_sets
│   ├── flashcards
│   ├── tests
│   ├── questions
│   └── test_results
│
├── collaboration
│   ├── groups
│   ├── group_members
│   ├── messages
│   └── message_receipts
│
├── planning
│   └── events
│
└── notification
    └── notifications
```

Nguyên tắc:

```text
Authentication Service
→ sở hữu identity schema

Study Service
→ sở hữu study schema

Learning Service
→ sở hữu learning schema
```

Một service không nên truy cập trực tiếp bảng private của service khác.

---

## 9. Cross-service communication

Không nên:

```text
Study Service
→ SELECT * FROM identity.auth_sessions
```

Nên:

```text
JWT validation
```

hoặc khi thật sự cần dữ liệu domain khác:

```text
Service A
   │
   ├── REST API
   │
   └── Event
        ▼
Service B
```

Giai đoạn đầu ưu tiên REST để dễ hiểu và debug.

Event/message broker chỉ thêm khi có nhu cầu rõ ràng.

---

## 10. Ví dụ luồng Study Session

```text
Android
   │
   │ login
   ▼
Authentication Service :8081
   │
   │ JWT
   ▼
Android
   │
   │ POST /study-sessions/start
   │ Authorization: Bearer JWT
   ▼
Study Service :8082
   │
   ├── validate JWT
   ├── lấy sub = userId
   └── tạo study_session
```

Ví dụ dữ liệu:

```text
study_sessions

id              = 15
user_id         = 8
activity_type   = OUTSIDE_STUDY
status          = WAITING
```

---

## 11. Study Time architecture

Study Service dùng chung cấu trúc:

```text
study_sessions
        │
        └── study_session_segments
```

`activity_type`:

```text
OUTSIDE_STUDY
FLASHCARD
TEST
GROUP_STUDY
...
```

Outside Study:

```text
Start session
     ↓
WAITING
     ↓
Face down
     ↓
STUDYING
     ↓
Pick up
     ↓
PAUSED
     ↓
Face down
     ↓
STUDYING
     ↓
Finish
     ↓
COMPLETED
```

Chỉ segment ở trạng thái học thực sự mới được tính vào thời gian.

---

## 12. Statistics data flow

Statistics không phải nguồn dữ liệu gốc.

Luồng dự kiến:

```text
Study Service ───────────────┐
                            │
Learning Service ────────────┼──→ Statistics Service
                            │
Collaboration Service ───────┘
```

Ví dụ:

```text
Daily total
Feature usage
Flashcard progress
Test result
Group comparison
Ranking
```

Giai đoạn đầu có thể query qua REST.

Sau này nếu cần hiệu năng cao hơn có thể chuyển sang event-driven aggregation.

---

## 13. Notification data flow

```text
Schedule Service ────────────┐
Message / Group ─────────────┼──→ Notification Service
Room Calling ────────────────┤
Flashcard Progress ──────────┘
```

Notification Service chỉ chịu trách nhiệm phát notification.

Business rule của nguồn vẫn thuộc service tạo event.

---

## 14. Local development ports

Đang dùng:

```text
8080  (dự phòng, chưa dùng)
8081  Authentication Service
8082  Time Service (backend/Time)
8083  Test Service
8084  Flashcard Service
8085  Meeting Service
8086  Group Service
```

Các port này chỉ là convention development và có thể thay đổi.

---

## 15. Debug strategy

Ưu điểm của kiến trúc này:

Ví dụ debug Outside Study:

```text
Run:
Authentication :8081
Time           :8082
```

Không cần chạy:

```text
Learning
Collaboration
Planning
Notification
Statistics
```

Debug Flashcard:

```text
Authentication
Flashcard
```

Debug Group / Chat:

```text
Authentication
Collaboration
```

Điều này giảm log noise và giảm số phần code phải quan tâm trong một phiên debug.

---

## 16. Không microservice hóa quá mức

Không nên:

```text
Auth Service
User Service
OTP Service
Refresh Token Service
StudySession Service
StudyAction Service
StudyGoal Service
Flashcard Service
Test Service
Group Service
Message Service
Calling Service
...
```

vì quá nhiều deployment nhỏ sẽ tăng độ phức tạp rất nhanh.

Nên:

```text
Identity
Study
Learning
Collaboration
Planning
Notification
Statistics
```

Đây là **coarse-grained service architecture**.

---

## 17. Lộ trình triển khai

### Đã hoàn thành

```text
Authentication (JWT, TOTP, Google, passkey, phiên, hồ sơ, ảnh đại diện)
Time (phiên học, học ngoài app, mục tiêu, lịch, thống kê)
Flashcard, Test (bài kiểm tra, luyện đề)
Group (nhóm, tin nhắn, tệp, FCM), Meeting (LiveKit)
Deploy VPS: Caddy + Cloudflare tunnel, chạy bằng tmux (docs/DEPLOY_VPS.md)
Android: đã nối toàn bộ các service trên
```

### Chưa làm / có thể làm tiếp

```text
- Tin nhắn nhóm realtime (WebSocket thay cho việc hỏi lại mỗi 3 giây)
- Trả lời, sửa tin; trạng thái đã đọc
- Tách Planning, Notification, Statistics khỏi Time/Group nếu cần
- API Gateway riêng, Docker Compose, centralized logging nếu quy mô tăng
```

Không cần dựng toàn bộ infrastructure trước khi business domain hoạt động.

---

## 18. Quy tắc đặt tên

Project folder:

```text
Authentication/
Study/
Learning/
Collaboration/
Planning/
Notification/
Statistics/
```

Spring Boot application:

```text
authentication_backend
study_backend
learning_backend
collaboration_backend
planning_backend
notification_backend
statistics_backend
```

Package nên phản ánh domain thay vì dùng package quá chung chung.

Ví dụ Study:

```text
com.studyy.study
├── controller
├── service
├── repository
├── entity
├── dto
├── security
├── exception
└── config
```

---

## 19. Dependency rule

Mỗi service có thể phụ thuộc vào contract của service khác, nhưng không phụ thuộc vào implementation nội bộ.

Ví dụ đúng:

```text
Study Service
→ JWT claims từ Authentication
```

Ví dụ không nên:

```text
Study Service
→ import AuthService.java
```

Hoặc:

```text
Study Service
→ đọc trực tiếp auth_sessions table
```

---

## 20. Kết luận

Kiến trúc backend StudyY được định hướng:

```text
Multi Spring Boot
+
Coarse-grained domain services
+
JWT authentication
+
API Gateway khi cần
+
Database ownership theo service
```

Không gom toàn bộ hệ thống vào một Spring Boot monolith.

Không tách một service cho từng API nhỏ.

Giai đoạn hiện tại chỉ cần:

```text
Authentication Service
+
Study Service
```

Sau khi mô hình này hoạt động ổn định mới mở rộng các service còn lại.
