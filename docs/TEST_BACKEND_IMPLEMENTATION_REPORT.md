# Báo cáo triển khai Test Backend — Issue Integration

- Repository: `RomeoDiTimJuliet/Do-An-NT118`
- Branch: `Debug_first_issue`
- Commit triển khai Phase 2–5: [`efbed52749c907070bee0eba72ceab0f3c3fb9be`](https://github.com/RomeoDiTimJuliet/Do-An-NT118/commit/efbed52749c907070bee0eba72ceab0f3c3fb9be)
- Không merge hoặc push vào `main`.

## 1. Đối chiếu với issue Dương cung cấp

| Hạng mục trong issue | Kết quả triển khai | Trạng thái |
|---|---|---|
| Android chỉ có một Base URL trỏ Auth; Auth chưa chuyển tiếp Test API | Auth Proxy chuyển tiếp `/api/v1/tests/**`, `/api/v1/attempts/**`, `/api/v1/public/tests/**` tới Test Service nội bộ mặc định `127.0.0.1:8083` | Đã có từ Phase 1 |
| Public Test phải truy cập không cần đăng nhập; private Test/Attempt cần Bearer | SecurityConfig cho phép public route và yêu cầu xác thực cho private route; proxy giữ Authorization | Đã có từ Phase 1 |
| Proxy cần giữ method/path/query/body/status/content type | TestProxyController chuyển tiếp các thành phần request/response và trả 503 envelope khi downstream không kết nối được | Đã có từ Phase 1 |
| Android unwrap yêu cầu response có `data`; error response trước đó thiếu `data` | ApiResponse thành công giữ `success/message/data`; ApiErrorResponse bổ sung `data: null`, vẫn giữ errors và timestamp | Bổ sung trong commit Phase 2–5 |
| Màn Completed cần danh sách lượt đã làm | Thêm `GET /api/v1/attempts/mine?page=&size=`; chỉ lọc status `SUBMITTED`, gồm user submit và timeout đã finalize; loại `IN_PROGRESS` | Bổ sung trong commit Phase 2–5 |
| Manual input cần tạo nhiều câu hỏi/đáp án trong một request | Thêm `POST /api/v1/tests/{testId}/questions/bulk`; validate toàn bộ trước khi ghi; transaction all-or-nothing; cập nhật questionCount khi thành công | Bổ sung trong commit Phase 2–5 |
| Bookmark / Saved | Không tạo bảng, không thêm endpoint | Cố ý loại khỏi scope |
| Deployment Test Service | Không thêm script/deployment/VPS/systemd/Caddy | Cố ý loại khỏi scope |
| Android screens | Không chỉnh sửa app Android | Để Dương/nhóm nối app sau |

## 2. Đối chiếu branch với main

Sau commit code Phase 2–5, GitHub compare ghi nhận branch `Debug_first_issue` đang **ahead 25 commits, behind 0** so với `main`. Như vậy branch không bị tụt so với main tại thời điểm kiểm tra.

Danh sách khác biệt branch-main còn chứa thay đổi đã tồn tại trước đợt này, ví dụ cấu hình IDE trong `backend/.idea`, Auth Proxy/Security Phase 1, các thay đổi JWT/session, Test controller/service/repository và các test khác. Không nên hiểu toàn bộ 25 commits là chỉ thuộc issue Test hiện tại. Commit triển khai mới của đợt này là commit nêu ở đầu báo cáo.

## 3. Tóm tắt code mới trong commit Phase 2–5

### Phase 2 — Chuẩn hóa error envelope

- `ApiErrorResponse` có thêm trường `data`.
- Factory `of(...)` và `validation(...)` luôn đặt `data = null`.
- Các lỗi validation vẫn có `errors`; timestamp vẫn được giữ.

### Phase 3 — Completed attempts

- Controller: `TestAttemptController` thêm GET `/attempts/mine`.
- Repository: truy vấn theo `userId + status`, sắp xếp `submittedAt DESC`, hỗ trợ Pageable.
- Service: map thành `AttemptMineItemResponse` gồm `attemptId, testId, title, correctCount, totalQuestions, submittedAt`.
- Bộ lọc dùng `TestAttemptStatus.SUBMITTED`. Luồng hết giờ vốn finalize attempt thành SUBMITTED với closedReason TIME_EXPIRED, vì vậy cũng được hiển thị trong Completed.

### Phase 4 — Bulk questions

- Endpoint: `POST /tests/{testId}/questions/bulk` (qua Auth gateway là `/api/v1/tests/{testId}/questions/bulk`).
- Body chứa `questions[]`; mỗi question có `content` và `options[]`.
- Mỗi question cần ít nhất 2 options, nội dung không rỗng và đúng 1 option có `correct=true`.
- Backend sinh questionOrder/optionOrder, kiểm tra owner và trạng thái editable.
- Method có `@Transactional`; nếu thao tác lưu bất kỳ question/option nào lỗi, toàn bộ transaction rollback. questionCount chỉ được tăng sau khi đã tạo xong tất cả câu hỏi.

### Phase 5 — Tài liệu

- Cập nhật `docs/API.md` để mô tả Test API, Completed và bulk contract.
- File checklist Postman riêng được đặt tại `docs/TEST_BACKEND_POSTMAN_CHECKLIST.md`.

## 4. Kiểm thử và việc còn lại

- Phase 1 đã có test source cho proxy forwarding và security trên branch.
- Trong phiên làm việc này, GitHub connector cho phép Mun đọc/ghi repository nhưng không cung cấp shell/JDK/Maven để chạy `mvnw.cmd clean test`; vì vậy Mun **không xác nhận Maven build/test đã pass**.
- Dương chạy Postman theo checklist riêng, sau đó chạy ở thư mục `backend\\Test\\test_backend`: `mvnw.cmd clean test`.
- Nếu build/test báo lỗi, gửi log đầy đủ để sửa tiếp trước khi merge/deploy.

## 5. Phạm vi không thay đổi

- Không có bookmark API hoặc bảng `test_bookmarks`.
- Không thay đổi Android.
- Không thêm deployment/VPS/systemd/Caddy.
- Không thay đổi `main`.
