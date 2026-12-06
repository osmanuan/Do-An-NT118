# Đặc tả Payload Thông báo FCM (Backend Notification Specification)

Tài liệu này quy định chuẩn dữ liệu gửi thông báo đẩy qua **Firebase Cloud Messaging (FCM HTTP v1 API)** từ phía Backend tới ứng dụng Android **StudyY**, đảm bảo đồng bộ 1:1 với cơ chế phân kênh (`NotificationChannel`), định tuyến dùng chung (`FireBaseMessagingService` / `NotificationRouter`), hiển thị thanh thông báo và điều hướng deep-link (`MainActivity`) ở phía Frontend.

---

## 1. Tổng quan kiến trúc FCM & 3 kênh thông báo trên Android

Ứng dụng StudyY đăng ký sẵn **3 kênh thông báo (`NotificationChannel`)** trong `StudyYApplication` (Android 8.0 / API 26 trở lên), tương ứng trực tiếp với 3 nhóm tính năng nghiệp vụ:

| Tính năng | `channelId` (Bắt buộc) | Tên hiển thị trên thiết bị | Mô tả kênh | Mức độ ưu tiên |
|---|---|---|---|---|
| **Flashcard** | `"flashcard"` | `Flashcard` | Thông báo nhắc ôn tập và cập nhật bộ thẻ Flashcard | `IMPORTANCE_HIGH` |
| **Test (Luyện đề)** | `"test"` | `Luyện đề` | Thông báo bài kiểm tra và nhắc nhở luyện đề | `IMPORTANCE_HIGH` |
| **Event (Lịch học & Sự kiện)** | `"event"` | `Lịch học & sự kiện` | Thông báo nhắc lịch học và sự kiện sắp diễn ra | `IMPORTANCE_HIGH` |

### Cơ chế xử lý dùng chung ở Frontend
- Trong 4 lớp theo dõi (`FireBaseMessagingService`, `FlashcardFireBaseMessagingService`, `TestFireBaseMessagingService`, `EventFireBaseMessagingService`), **`FireBaseMessagingService`** (thuộc module `notifications/tracking`) đóng vai trò **bộ tiếp nhận và điều phối dùng chung (`MESSAGING_EVENT`)**.
- Dựa vào trường `data.type` từ Backend, `FireBaseMessagingService` kết hợp cùng `NotificationRouter` phân loại thông báo vào đúng 1 trong 3 kênh (`"flashcard"`, `"test"`, `"event"`), định dạng nội dung hiển thị (màu nền `#F6F8FD` — `R.color.study_bg`, icon logo ứng dụng `R.drawable.ic_studyy_logo` cho cả `smallIcon` và `largeIcon`), và gắn `PendingIntent` để điều hướng khi người dùng chạm vào thông báo.
- Khi ứng dụng đang ở trạng thái **background** hoặc **killed**, hệ thống Android tự hiển thị thông báo dựa vào `notification` payload và `android.notification.channel_id` (đồng thời lấy icon/màu mặc định từ `AndroidManifest.xml`), sau đó truyền toàn bộ các cặp khóa-giá trị trong `data` sang `MainActivity` dưới dạng `Intent` extras khi người dùng nhấn mở.

---

## 2. Quy chuẩn cấu trúc chung của FCM HTTP v1 Message

Khi gọi FCM HTTP v1 API (`POST https://fcm.googleapis.com/v1/projects/{project_id}/messages:send`), Backend cần tuân thủ các quy tắc bắt buộc sau:

1. **Hỗ trợ và khuyến nghị gửi đồng thời cả `notification` và `data` payload**:
   - Frontend hỗ trợ cả payload chứa đồng thời `notification` + `data` lẫn payload chỉ chứa `data` (`data`-only).
   - **Khuyến nghị bắt buộc cho môi trường thực tế**: Backend luôn gửi **đồng thời cả `notification` và `data`**. Khi app đang chạy nền hoặc bị tắt hoàn toàn (background/killed), `notification` giúp Android hiển thị thông báo tức thì lên khay hệ thống (System Tray), còn `data` cung cấp thông tin định tuyến và tham số deep-link cho `MainActivity`.
2. **Mọi giá trị trong `data` bắt buộc là `String`**:
   - Theo chuẩn FCM, `data` là ánh xạ `Map<String, String>`. Mọi giá trị số nguyên (như `setId`, `testId`, `attemptId`) đều **phải ép kiểu sang chuỗi** (ví dụ: `"42"`, `"15"`, `"108"`), tuyệt đối không gửi dạng số JSON (`42`), boolean hoặc object/array lồng nhau.
3. **Bắt buộc khai báo `android.notification.channel_id`**:
   - Trong mọi thông báo có khối `notification`, Backend **bắt buộc** khai báo `message.android.notification.channel_id` với một trong 3 giá trị: `"flashcard"`, `"test"`, hoặc `"event"`, **khớp chính xác 1:1 với `data.type`**.
   - Nếu thiếu trường này khi app ở background/killed, Android sẽ đẩy thông báo vào kênh mặc định thay vì kênh tính năng tương ứng.

### Cấu trúc các trường dùng chung

#### Khối `notification` (Khuyến nghị luôn điền đầy đủ)
| Trường | Kiểu | Bắt buộc | Mô tả |
|---|---|---|---|
| `title` | `String` | Khuyến nghị | Tiêu đề hiển thị trên thanh thông báo (đặc biệt khi app ở background/killed). |
| `body` | `String` | Khuyến nghị | Nội dung tóm tắt hiển thị trên thanh thông báo. |

#### Khối `android.notification`
| Trường | Kiểu | Bắt buộc | Mô tả |
|---|---|---|---|
| `channel_id` | `String` | **Bắt buộc** | Một trong 3 giá trị: `"flashcard"`, `"test"`, `"event"` (khớp với `data.type`). |

#### Khối `data` (Các trường chung)
| Trường | Kiểu | Bắt buộc | Mô tả |
|---|---|---|---|
| `type` | `String` | **Bắt buộc** | Xác định tính năng & kênh nhận: `"flashcard"`, `"test"`, hoặc `"event"`. Frontend xử lý theo kiểu không phân biệt hoa/thường và tự cắt khoảng trắng hai đầu (đồng thời chấp nhận `"schedule"` như alias phòng thủ của `"event"`, nhưng Backend chuẩn hóa gửi `"event"`). |
| `title` | `String` | Tùy chọn | Tiêu đề dự phòng nếu thiếu `notification.title`. Riêng với `type = "event"`, đây là trường chuẩn mang **tiêu đề sự kiện**. |
| `body` | `String` | Tùy chọn | Nội dung dự phòng nếu thiếu `notification.body`. |

---

## 3. Đặc tả chi tiết cho từng `type`

### 3.1. `type = "flashcard"` (Kênh `"flashcard"`)

#### Bảng đặc tả trường `notification` & `data`
| Vị trí | Trường | Kiểu | Bắt buộc | Giá trị / Định dạng & Ghi chú |
|---|---|---|---|---|
| `android.notification` | `channel_id` | `String` | **Bắt buộc** | `"flashcard"` |
| `notification` | `title` | `String` | Khuyến nghị | Ví dụ: `"Đến giờ ôn tập Flashcard!"` |
| `notification` | `body` | `String` | Khuyến nghị | Ví dụ: `"Bạn có bộ thẻ Từ vựng IELTS Unit 5 cần ôn tập hôm nay."` |
| `data` | `type` | `String` | **Bắt buộc** | `"flashcard"` |
| `data` | `setId` | `String` | Tùy chọn | Chuỗi số nguyên dương là ID của bộ thẻ (ví dụ `"42"`). Bỏ trống hoặc không gửi nếu muốn mở màn hình danh sách bộ thẻ. *(Frontend cũng hỗ trợ alias `flashcardSetId` hoặc `id`, nhưng Backend chuẩn hóa gửi `setId`).* |
| `data` | `title` | `String` | Tùy chọn | Tiêu đề dự phòng khi gửi `data`-only hoặc khi thiếu `notification.title`. |
| `data` | `body` | `String` | Tùy chọn | Nội dung dự phòng khi gửi `data`-only hoặc khi thiếu `notification.body`. |

#### Hành vi hiển thị & Điều hướng Deep-link
- **Hiển thị**: Thông báo xuất hiện trên kênh `"flashcard"` với tiêu đề `notification.title` (hoặc `data.title`) và nội dung `notification.body` (hoặc `data.body`).
- **Điều hướng khi nhấn vào thông báo**:
  - **Trường hợp có `setId` hợp lệ (`setId > 0`)**: Mở trực tiếp màn hình học thẻ Flashcard (`R.id.cl_flashcard_card_base_root` — `FlashcardCardFragment`) và truyền tham số `flashcard_set_id = Long.parseLong(setId)`.
  - **Trường hợp không có `setId`** (hoặc `setId` rỗng, `"0"`, `<= 0`, không phải số): Mở trực tiếp màn hình danh sách bộ thẻ Flashcard (`R.id.cl_flashcard_base_root` — `FlashcardBaseFragment`).

#### Ví dụ JSON FCM HTTP v1 — Trường hợp 1: Có `setId` (Mở thẳng bộ thẻ)
```json
{
  "message": {
    "token": "<FCM_DEVICE_TOKEN>",
    "notification": {
      "title": "Đến giờ ôn tập Flashcard!",
      "body": "Bộ thẻ \"IELTS Vocabulary - Unit 5\" đang chờ bạn ôn lại."
    },
    "android": {
      "priority": "HIGH",
      "notification": {
        "channel_id": "flashcard"
      }
    },
    "data": {
      "type": "flashcard",
      "setId": "42",
      "title": "Đến giờ ôn tập Flashcard!",
      "body": "Bộ thẻ \"IELTS Vocabulary - Unit 5\" đang chờ bạn ôn lại."
    }
  }
}
```

#### Ví dụ JSON FCM HTTP v1 — Trường hợp 2: Không có `setId` (Mở danh sách Flashcard)
```json
{
  "message": {
    "token": "<FCM_DEVICE_TOKEN>",
    "notification": {
      "title": "Nhắc nhở ôn tập Flashcard",
      "body": "Hãy dành 10 phút hôm nay để ôn tập các bộ thẻ của bạn."
    },
    "android": {
      "priority": "HIGH",
      "notification": {
        "channel_id": "flashcard"
      }
    },
    "data": {
      "type": "flashcard",
      "title": "Nhắc nhở ôn tập Flashcard",
      "body": "Hãy dành 10 phút hôm nay để ôn tập các bộ thẻ của bạn."
    }
  }
}
```

---

### 3.2. `type = "test"` (Kênh `"test"`)

#### Bảng đặc tả trường `notification` & `data`
| Vị trí | Trường | Kiểu | Bắt buộc | Giá trị / Định dạng & Ghi chú |
|---|---|---|---|---|
| `android.notification` | `channel_id` | `String` | **Bắt buộc** | `"test"` |
| `notification` | `title` | `String` | Khuyến nghị | Ví dụ: `"Bài kiểm tra mới đã sẵn sàng"` |
| `notification` | `body` | `String` | Khuyến nghị | Ví dụ: `"Nhấn để bắt đầu làm đề Kiểm tra giữa kỳ NT118."` |
| `data` | `type` | `String` | **Bắt buộc** | `"test"` |
| `data` | `testId` | `String` | Tùy chọn | Chuỗi số nguyên dương là ID bài kiểm tra (ví dụ `"15"`). Bỏ trống hoặc không gửi nếu muốn mở danh sách bài kiểm tra. *(Frontend cũng hỗ trợ alias `id`, nhưng Backend chuẩn hóa gửi `testId`).* |
| `data` | `attemptId` | `String` | Tùy chọn | Chuỗi số nguyên dương là ID lượt làm bài đang dở (ví dụ `"108"`) nếu muốn mở tiếp lượt làm bài cụ thể; mặc định `"0"` hoặc không gửi. |
| `data` | `title` | `String` | Tùy chọn | Tiêu đề dự phòng khi gửi `data`-only hoặc khi thiếu `notification.title`. |
| `data` | `body` | `String` | Tùy chọn | Nội dung dự phòng khi gửi `data`-only hoặc khi thiếu `notification.body`. |

#### Hành vi hiển thị & Điều hướng Deep-link
- **Hiển thị**: Thông báo xuất hiện trên kênh `"test"` với tiêu đề `notification.title` (hoặc `data.title`) và nội dung `notification.body` (hoặc `data.body`).
- **Điều hướng khi nhấn vào thông báo**:
  - **Trường hợp có `testId` hợp lệ (`testId > 0`)**: Mở trực tiếp màn hình làm bài kiểm tra (`R.id.cl_test_taking_root` — `TestTakingFragment`) với tham số `testId` (`long`) và `attemptId` (`long`, mặc định `0L` nếu không truyền). Khi `attemptId <= 0L` và trên máy chưa có lượt làm bài đang hoạt động, `TestTakingRepository` ở Frontend sẽ tự động gọi `POST /tests/{id}/attempts` để khởi tạo hoặc khôi phục lượt làm bài thực từ Backend cùng thời gian hết hạn từ server.
  - **Trường hợp không có `testId`** (hoặc `testId` rỗng, `"0"`, `<= 0`, không phải số): Mở trực tiếp màn hình danh sách bài kiểm tra (`R.id.cl_test_explore_root` — `TestBaseFragment`).

#### Ví dụ JSON FCM HTTP v1 — Trường hợp 1: Có `testId` (Mở thẳng màn hình làm bài)
```json
{
  "message": {
    "token": "<FCM_DEVICE_TOKEN>",
    "notification": {
      "title": "Bài kiểm tra giữa kỳ NT118",
      "body": "Đề thi đã mở. Nhấn để vào làm bài ngay!"
    },
    "android": {
      "priority": "HIGH",
      "notification": {
        "channel_id": "test"
      }
    },
    "data": {
      "type": "test",
      "testId": "15",
      "attemptId": "108",
      "title": "Bài kiểm tra giữa kỳ NT118",
      "body": "Đề thi đã mở. Nhấn để vào làm bài ngay!"
    }
  }
}
```
*(Ghi chú: Nếu mở bài kiểm tra mới chưa có lượt làm bài trước đó, Backend chỉ cần gửi `"testId": "15"` và có thể bỏ qua trường `"attemptId"`.)*

#### Ví dụ JSON FCM HTTP v1 — Trường hợp 2: Không có `testId` (Mở danh sách bài kiểm tra)
```json
{
  "message": {
    "token": "<FCM_DEVICE_TOKEN>",
    "notification": {
      "title": "Đã có bộ đề luyện tập mới",
      "body": "Khám phá các bài kiểm tra mới cập nhật trong tuần này."
    },
    "android": {
      "priority": "HIGH",
      "notification": {
        "channel_id": "test"
      }
    },
    "data": {
      "type": "test",
      "title": "Đã có bộ đề luyện tập mới",
      "body": "Khám phá các bài kiểm tra mới cập nhật trong tuần này."
    }
  }
}
```

---

### 3.3. `type = "event"` (Kênh `"event"`)

#### Bảng đặc tả trường `notification` & `data`
| Vị trí | Trường | Kiểu | Bắt buộc | Giá trị / Định dạng & Ghi chú |
|---|---|---|---|---|
| `android.notification` | `channel_id` | `String` | **Bắt buộc** | `"event"` |
| `notification` | `title` | `String` | Khuyến nghị | **Mang tiêu đề sự kiện** (giống `data.title`), ví dụ: `"Workshop Ôn thi Android"` để hiển thị nhất quán khi app chạy nền/tắt. |
| `notification` | `body` | `String` | Khuyến nghị | **Mang thời gian + mô tả sự kiện** (ví dụ: `"09:00 - 10:30 • Phòng B1.04 - Mang theo laptop cá nhân"`) để hiển thị nhất quán trên khay hệ thống khi app đang chạy nền/tắt. |
| `data` | `type` | `String` | **Bắt buộc** | `"event"` *(Frontend chấp nhận `"schedule"` như alias phòng thủ, Backend chuẩn hóa gửi `"event"`).* |
| `data` | `title` | `String` | **Bắt buộc** | Tiêu đề sự kiện. Nếu thiếu sẽ fallback sang `notification.title`. *(Alias hỗ trợ: `eventTitle`).* |
| `data` | `time` | `String` | **Bắt buộc** | Chuỗi thời gian diễn ra sự kiện, ví dụ `"09:00 - 10:30"` hoặc `"Hôm nay · 19:30"`. *(Alias hỗ trợ: `eventTime`).* |
| `data` | `description` | `String` | **Bắt buộc** | Mô tả chi tiết sự kiện. Nếu thiếu sẽ fallback sang `notification.body`. *(Alias hỗ trợ: `eventDescription`, `note`).* |
| `data` | `screen` | `String` | **Bắt buộc** | Loại màn hình Home đích:<br>- `"home"` (hoặc `"cl_home_root"`): mở màn hình Trang chủ chính (`R.id.cl_home_root`).<br>- `"home_view_all"` (hoặc `"cl_home_view_all_root"`, alias: `"view_all"`, `"all"`): mở màn hình Trang chủ xem tất cả sự kiện/nhiệm vụ (`R.id.cl_home_view_all_root`).<br>*(Alias hỗ trợ cho tên khóa: `screenType`, `targetScreen`).* |

#### Hành vi hiển thị & Điều hướng Deep-link
- **Hiển thị trên thanh thông báo**:
  - Khi thông báo được xử lý qua `FireBaseMessagingService` (foreground hoặc `data`-only):
    - `contentTitle` = giá trị `title` của sự kiện.
    - Khi có cả `time` và `description`:
      - Dòng thu gọn (`contentText`) = `"{time} • {description}"`
      - Nội dung mở rộng (`BigTextStyle` / `bigText`) = `"{time}\n{description}"`
    - Nếu chỉ có `time` hoặc chỉ có `description`: hiển thị trường hiện có.
  - Khi app ở trạng thái **background/killed**, Android System Tray dùng trực tiếp `notification.title` và `notification.body`. Vì vậy **Backend cần gán `notification.title` = tiêu đề sự kiện và `notification.body` = `"{time} • {description}"`** để trải nghiệm hiển thị đồng nhất giữa mọi trạng thái ứng dụng.
- **Điều hướng khi nhấn vào thông báo**:
  - `screen = "home"` (hoặc `"cl_home_root"`, hoặc rỗng/giá trị không xác định): mở màn hình Trang chủ (`R.id.cl_home_root` — `HomeFragment`).
  - `screen = "home_view_all"` (hoặc `"cl_home_view_all_root"`, `"view_all"`, `"all"`): mở màn hình Xem tất cả trên Trang chủ (`R.id.cl_home_view_all_root` — `AllFragment`).

#### Ví dụ JSON FCM HTTP v1 — Trường hợp 1: `screen = "home"`
```json
{
  "message": {
    "token": "<FCM_DEVICE_TOKEN>",
    "notification": {
      "title": "Workshop Ôn tập NT118",
      "body": "09:00 - 10:30 • Thảo luận đồ án và giải đáp thắc mắc trên phòng học trực tuyến."
    },
    "android": {
      "priority": "HIGH",
      "notification": {
        "channel_id": "event"
      }
    },
    "data": {
      "type": "event",
      "title": "Workshop Ôn tập NT118",
      "time": "09:00 - 10:30",
      "description": "Thảo luận đồ án và giải đáp thắc mắc trên phòng học trực tuyến.",
      "screen": "home"
    }
  }
}
```

#### Ví dụ JSON FCM HTTP v1 — Trường hợp 2: `screen = "home_view_all"`
```json
{
  "message": {
    "token": "<FCM_DEVICE_TOKEN>",
    "notification": {
      "title": "Tổng hợp lịch học hôm nay",
      "body": "Hôm nay · 19:30 • Bạn có 3 sự kiện và nhiệm vụ sắp đến hạn trong tuần này."
    },
    "android": {
      "priority": "HIGH",
      "notification": {
        "channel_id": "event"
      }
    },
    "data": {
      "type": "event",
      "title": "Tổng hợp lịch học hôm nay",
      "time": "Hôm nay · 19:30",
      "description": "Bạn có 3 sự kiện và nhiệm vụ sắp đến hạn trong tuần này.",
      "screen": "home_view_all"
    }
  }
}
```

---

## 4. Bảng tổng hợp Mapping & Lưu ý xử lý dữ liệu biên

### 4.1. Bảng tổng hợp ánh xạ `type` -> `channelId` -> `destination` -> `extras/args`

| `data.type` | `android.notification.channel_id` (`channelId`) | Điều kiện dữ liệu `data` | Đích điều hướng Frontend (`destination`) | Intent Extras nội bộ (khi tap từ `FireBaseMessagingService`) | Bundle Args truyền vào Navigation Fragment |
|---|---|---|---|---|---|
| `"flashcard"` | `"flashcard"` | Có `setId` hợp lệ (`> 0`) | `R.id.cl_flashcard_card_base_root` (`FlashcardCardFragment`) | `studyy_notif_type = "flashcard"`<br>`studyy_notif_flashcard_set_id = <long>` | `flashcard_set_id` (`long`) |
| `"flashcard"` | `"flashcard"` | Thiếu `setId` hoặc `setId <= 0` / không hợp lệ | `R.id.cl_flashcard_base_root` (`FlashcardBaseFragment`) | `studyy_notif_type = "flashcard"` | *(Không có)* |
| `"test"` | `"test"` | Có `testId` hợp lệ (`> 0`) | `R.id.cl_test_taking_root` (`TestTakingFragment`) | `studyy_notif_type = "test"`<br>`studyy_notif_test_id = <long>`<br>`studyy_notif_attempt_id = <long>` | `testId` (`long`)<br>`attemptId` (`long`, mặc định `0L`) |
| `"test"` | `"test"` | Thiếu `testId` hoặc `testId <= 0` / không hợp lệ | `R.id.cl_test_explore_root` (`TestBaseFragment`) | `studyy_notif_type = "test"` | *(Không có)* |
| `"event"` *(hoặc alias `"schedule"`)* | `"event"` | `screen = "home"` (hoặc `"cl_home_root"`, rỗng, giá trị lạ) | `R.id.cl_home_root` (`HomeFragment`) | `studyy_notif_type = "event"`<br>`studyy_notif_home_screen = "home"` | *(Không có)* |
| `"event"` *(hoặc alias `"schedule"`)* | `"event"` | `screen = "home_view_all"` (hoặc `"cl_home_view_all_root"`, `"view_all"`, `"all"`) | `R.id.cl_home_view_all_root` (`AllFragment`) | `studyy_notif_type = "event"`<br>`studyy_notif_home_screen = "home_view_all"` | *(Không có)* |

### 4.2. Các lưu ý xử lý dữ liệu biên (Edge Cases)

1. **Thiếu ID hoặc ID không hợp lệ (`""`, `"0"`, số âm, chuỗi chữ cái như `"abc"`)**:
   - Với `flashcard`: Frontend tự động fallback về màn hình danh sách bộ thẻ (`R.id.cl_flashcard_base_root`) thay vì crash hoặc mở màn hình rỗng.
   - Với `test`: Frontend tự động fallback về màn hình danh sách bài kiểm tra (`R.id.cl_test_explore_root`).
   - Với `attemptId` trong `test`: nếu thiếu hoặc không hợp lệ, mặc định bằng `0L` để màn hình làm bài tự gọi API khởi tạo/khôi phục lượt làm bài hợp lệ trên server.
2. **Thiếu `data.type` hoặc `data.type` không thuộc danh sách hỗ trợ**:
   - `NotificationRouter.resolve(...)` trả về `null` an toàn; thông báo không được định tuyến vào các kênh tính năng và không thực hiện điều hướng sai màn hình.
   - Lưu ý không dùng giá trị `type` ngoài `"flashcard"`, `"test"`, `"event"`.
3. **So sánh `data`-only với `notification` + `data`**:
   - **Foreground**: Cả hai dạng đều đi qua `FireBaseMessagingService.onMessageReceived(...)`.
   - **Background / Killed**: Nếu chỉ gửi `data`-only, hệ điều hành trên nhiều thiết bị Android (đặc biệt các máy tiết kiệm pin OEM) có thể hạn chế hoặc trì hoãn đánh thức service. Khi gửi **`notification` + `data`** kèm **`android.notification.channel_id`**, hệ thống Android hiển thị thông báo ngay lập tức đúng kênh, đồng thời vẫn đính kèm các key trong `data` vào `Intent` để `MainActivity` xử lý khi người dùng nhấn mở.
4. **Trạng thái Background tap vs Foreground tap & Khởi động lạnh/nóng**:
   - Khi người dùng nhấn thông báo lúc app đang chạy nền hoặc mới mở (`onCreate` hoặc `onNewIntent` do `MainActivity` cấu hình `android:launchMode="singleTop"`), `MainActivity` đọc được cả nhóm key nội bộ `studyy_notif_*` (từ tap thông báo tạo bởi `FireBaseMessagingService`) lẫn nhóm key thô từ FCM (`type`, `setId`, `testId`, `attemptId`, `screen`, `title`, `time`, `description`, ...).
   - Các trường metadata không phải chuỗi do FCM tự gắn thêm vào `Intent` (như `google.sent_time` kiểu `Long`, `google.ttl` kiểu `Integer`) được Frontend trích xuất an toàn qua `Object` (tránh lỗi `ClassCastException`).
   - Sau khi điều hướng thành công, Frontend tự động ẩn màn hình splash (nếu đang hiển thị) và xóa sạch toàn bộ extras thông báo khỏi `Intent` để tránh việc xoay màn hình hoặc tái tạo `Activity` kích hoạt điều hướng lặp lại.
5. **Trạng thái chưa đăng nhập (`loggedIn == false`)**:
   - Nếu người dùng chưa đăng nhập hoặc phiên đã hết hạn khi nhấn vào thông báo, `MainActivity` vẫn giữ nguyên luồng xác thực (`auth_nav`), không điều hướng vượt quyền vào các màn hình nội bộ.
6. **Giá trị `screen` không xác định trong `event`**:
   - Nếu Backend gửi nhầm giá trị `screen` lạ, Frontend mặc định điều hướng an toàn về `R.id.cl_home_root` (`HomeFragment`). Tuy nhiên Backend vẫn cần gửi đúng `"home"` hoặc `"home_view_all"` theo đặc tả.
