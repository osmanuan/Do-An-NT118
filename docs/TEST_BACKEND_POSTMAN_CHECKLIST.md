# Postman checklist — Test Backend qua Auth Gateway

## 1. Chuẩn bị Environment

Tạo environment trong Postman với các biến:

| Variable | Ví dụ | Ý nghĩa |
|---|---|---|
| `BASE_URL` | `https://studxy-api.finnvnoi.top/api/v1` | Auth gateway; local có thể dùng `http://localhost:8081/api/v1` |
| `ACCESS_TOKEN` | token lấy từ Auth login | Chỉ lưu token, không thêm tiền tố Bearer |
| `TEST_ID` | ID bài test nháp | Lưu từ response tạo Test |
| `ATTEMPT_ID` | ID lượt làm bài | Lưu từ response start attempt |

Với request private, chọn Bearer Token và đặt token là `{{ACCESS_TOKEN}}`. Request JSON đặt `Content-Type: application/json`.

## 2. Kiểm tra Auth Proxy và Security

| # | Method | URL | Token | Kết quả mong đợi |
|---|---|---|---|---|
| 1 | GET | `{{BASE_URL}}/public/tests?q=` | Không | 200; có envelope `success/message/data` |
| 2 | GET | `{{BASE_URL}}/public/tests?q=` | Token hợp lệ hoặc không có token | Vẫn truy cập public được |
| 3 | GET | `{{BASE_URL}}/tests/mine` | Không | 401 |
| 4 | GET | `{{BASE_URL}}/attempts/mine` | Không | 401 |
| 5 | GET | `{{BASE_URL}}/tests/mine` | Bearer sai/hết hạn | 401 |

Nếu Test Service đang tắt, request public qua proxy có thể trả 503; điều này chứng minh request đã qua rule public và proxy đã thử gọi downstream. Khi Test Service hoạt động, kết quả mong đợi là response public bình thường.

## 3. Tạo Test và bulk questions

### 3.1 Tạo Test nháp

- Method: POST
- URL: `{{BASE_URL}}/tests`
- Token: Bearer
- Body: dùng payload CreateTest hiện tại trong Postman guide / API docs.
- Expected: 201, `success=true`, dữ liệu Test nằm trong `data`. Lưu `data.id` thành `TEST_ID`.

### 3.2 Tạo nhiều câu hỏi hợp lệ

- Method: POST
- URL: `{{BASE_URL}}/tests/{{TEST_ID}}/questions/bulk`
- Token: Bearer
- Body:

```json
{
  "questions": [
    {
      "content": "Câu hỏi thứ nhất?",
      "options": [
        { "content": "Đáp án A", "correct": true },
        { "content": "Đáp án B", "correct": false }
      ]
    },
    {
      "content": "Câu hỏi thứ hai?",
      "options": [
        { "content": "Đáp án C", "correct": false },
        { "content": "Đáp án D", "correct": true },
        { "content": "Đáp án E", "correct": false }
      ]
    }
  ]
}
```

Expected: 201; `data` là mảng hai QuestionResponse; mỗi câu có options và thứ tự được backend sinh.

Sau đó gọi GET `{{BASE_URL}}/tests/{{TEST_ID}}/questions`, xác nhận có hai câu vừa tạo. Kiểm tra chi tiết Test để xác nhận `questionCount` tăng đúng 2.

### 3.3 Validation và rollback

Chạy từng request lỗi sau, mỗi lần dùng body riêng:

1. `questions: []` → 400.
2. Question content rỗng / chỉ có khoảng trắng → 400.
3. Question có 1 option → 400.
4. Question không có option đúng → 400.
5. Question có 2 options cùng `correct=true` → 400.
6. Option thiếu `correct`, hoặc content rỗng → 400.
7. Body gồm question đầu hợp lệ, question sau không hợp lệ → 400.

Với test số 7, gọi lại GET questions và kiểm tra question hợp lệ ở đầu request cũng **không được lưu**. `questionCount` cũng không được tăng. Đây là kiểm tra transaction all-or-nothing.

### 3.4 Kiểm tra owner và trạng thái Test

- Dùng token user khác gọi bulk trên `TEST_ID` không thuộc user đó → 403.
- Gọi bulk với Test đã PUBLISHED → 409.

## 4. Kiểm tra Completed

1. Chuẩn bị một Test PUBLISHED có câu hỏi hợp lệ.
2. POST `{{BASE_URL}}/tests/{testId}/attempts` để bắt đầu lượt làm; lưu `attemptId` thành `ATTEMPT_ID`.
3. Khi chưa submit, gọi GET `{{BASE_URL}}/attempts/mine?page=0&size=10`: lượt đang `IN_PROGRESS` không được xuất hiện.
4. POST `{{BASE_URL}}/attempts/{{ATTEMPT_ID}}/submit`.
5. Gọi lại GET `{{BASE_URL}}/attempts/mine?page=0&size=10`: lượt vừa submit phải xuất hiện.
6. Kiểm tra mỗi item có `attemptId`, `testId`, `title`, `correctCount`, `totalQuestions`, `submittedAt`.
7. Kiểm tra pagination bằng `page=0&size=1` và `page=1&size=1`.
8. Tạo một lượt khác, để hết thời gian rồi submit/finalize. Lượt có `closedReason=TIME_EXPIRED` vẫn phải xuất hiện trong Completed vì status cuối là `SUBMITTED`.

## 5. Kiểm tra response envelope

Response thành công phải có dạng:

```json
{
  "success": true,
  "message": "...",
  "data": {}
}
```

Response lỗi phải có `data: null`; validation có thể có `errors`, và error DTO giữ `timestamp`:

```json
{
  "success": false,
  "message": "...",
  "data": null,
  "errors": null,
  "timestamp": "2026-12-03T00:00:00Z"
}
```

Kiểm tra status code: 200 đọc/cập nhật; 201 tạo; 204 xóa; 400 payload/nghiệp vụ không hợp lệ; 401 thiếu/sai token; 403 không có quyền; 404 không tìm thấy; 409 sai trạng thái; 503 Auth/Test dependency không khả dụng.

## 6. Regression cho các Test API có sẵn

Sau khi hoàn thành hai phần trên, chạy lại flow hiện tại:

- GET `/public/tests?q=...`.
- GET `/public/tests/{testId}` và GET `/public/tests/code/{code}`.
- GET `/tests/mine` và GET `/tests/{testId}`.
- POST `/tests/{testId}/publish`.
- POST `/tests/{testId}/attempts`.
- PUT `/attempts/{attemptId}/answer`.
- POST `/attempts/{attemptId}/submit`.
- GET `/attempts/{attemptId}/result`.
- GET `/attempts/{attemptId}/review?filter=all`, `correct`, `wrong`.

Chạy Delete cuối cùng nếu cần vì sẽ xóa/soft-delete dữ liệu đang dùng trong flow. Bookmark/Saved không nằm trong scope.
