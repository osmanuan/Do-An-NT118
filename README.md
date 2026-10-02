<!-- Banner -->
<p align="center">
  <a href="https://www.uit.edu.vn/" title="Trường Đại học Công nghệ Thông tin">
    <img src="https://i.imgur.com/WmMnSRt.png" alt="Trường Đại học Công nghệ Thông tin | University of Information Technology">
  </a>
</p>

<h1 align="center"><b>PHÁT TRIỂN ỨNG DỤNG TRÊN THIẾT BỊ DI ĐỘNG</b></h1>

<h2 align="center">ỨNG DỤNG HỖ TRỢ HỌC TẬP NHÓM</h2>

<p align="center">
  Tên dự án và một số thông tin trình bày hiện là tên tạm, sẽ được nhóm cập nhật sau.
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

Repository hiện có web prototype để thử nghiệm trải nghiệm người dùng. Ứng dụng Android và backend thật vẫn chưa được triển khai:

| Hạng mục | Trạng thái |
| --- | --- |
| Đặc tả chức năng | Đã có trong file XLSX |
| Web prototype | Có tại [`web/`](web) |
| Source code Android | Chưa có trong repository |
| Source code backend | Chưa có trong repository |
| Cấu hình Android/backend | Chưa có |
| Roadmap triển khai | Xem [PHASE.md](PHASE.md) |

Web prototype chạy bằng dữ liệu mock để kiểm tra UI/UX; chưa có đăng nhập, database, API hoặc realtime. Các lệnh Android/backend sẽ được bổ sung khi source code tương ứng được đưa vào repo.

## Chạy web prototype

Yêu cầu: + Node.js 20 trở lên. 

	 + pnpm package manager.

Lệnh kiểm tra:
 
```bash
node -v
pnpm -v
```

Nếu chưa có pnpm package manager:

Window ( Run as Administrator )
```bash
corepack enable
```
Linux
```bash
sudo corepack enable
```

Nếu đã có pnpm package manager:

```bash
cd web
 pnpm install
 pnpm dev
```

Mở địa chỉ Vite in ra trên terminal, thường là `http://localhost:5173`.

Để kiểm tra production build:

```bash
 pnpm build
```

Prototype hiện minh họa dashboard, timer phiên học, flashcard và study circle bằng mock data. Nó được đặt trong `web/` để tách biệt với Android app và backend sẽ triển khai sau này.

## Phạm vi chức năng

| API / module | Mục đích | Chức năng chính |
| --- | --- | --- |
| `UserAPI` | Tài khoản và hồ sơ | Đăng ký bằng Google hoặc số điện thoại, đăng nhập, access/refresh token, xác thực OTP, quên/đổi mật khẩu, hồ sơ, đăng xuất và xóa tài khoản |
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

## Kiến trúc dự kiến

Đặc tả hiện tại mô tả kiến trúc ở mức chức năng, chưa chứa source code hoặc sơ đồ triển khai hoàn chỉnh:

```text
Android app (Java + XML, MVVM)
        |
        | REST API (Spring Boot) + Retrofit 2 / heartbeat
        v
Backend services (Spring Boot)
  |-- User, Study Session, Flashcard, Test, Group, Schedule, Statistic
  |-- Message, Notification, Map, Place Review
  `-- WebRTC / LiveKit cho cuộc gọi
        |
  `-- Dịch vụ bên ngoài: Google, OTP, MapBox, Google Map,
      Google Calendar ICS, Firebase Cloud Messaging, LiveKit
```

## Phần mềm và dịch vụ sử dụng

Các phần mềm và dịch vụ được ghi trong file đặc tả:

| Thành phần | Công nghệ / dịch vụ |
| --- | --- |
| Ứng dụng Android | Android Studio, Java, XML, MVVM |
| Xác thực | OAuth / Google Sign-In, OTP số điện thoại |
| Giao diện | Material Design Components, Figma, Lottie |
| API và kiểm thử API | REST API, Spring Boot, Retrofit 2, Postman |
| Cơ sở dữ liệu | PostgreSQL, SQLite |
| Cuộc gọi và truyền media | WebRTC, LiveKit |
| Vị trí và bản đồ | GPS, MapBox, Google Map |
| Lịch | Google Calendar ICS |
| Thông báo | Firebase Cloud Messaging, Notification Compact |

## Định dạng dữ liệu flashcard

Theo đặc tả:

- Người dùng có thể tự nhập flashcard.
- Với `.txt` hoặc `.md`, mặt trước và mặt sau được tách bằng dấu `-`.
- Với `.csv` hoặc `.xlsx`, dữ liệu được đọc theo cột.

### File đặc tả

File [Dac-ta-do-an.csv](Dac-ta-do-an.csv) là nguồn đặc tả chức năng và phần mềm được sử dụng.

## Cấu trúc repository hiện tại

```text
.
├── Dac-ta-do-an.xlsx          # File đặc tả chức năng
├── Dac-ta-do-an.csv           # Bản sao nhị phân của file XLSX, cần chuẩn hóa
├── PHASE.md                   # Roadmap triển khai
└── README.md                  # Tổng quan dự án
```



## Thông tin môn học

- **Tên môn học:** Phát triển ứng dụng trên thiết bị di động
- **Mã môn học:** NT118
- **Mã lớp:** NT118.R15 
- **Năm học:** HK1 (2026 - 2027)
- **Giảng viên:** TS. Thái Huy Tân

> Thông tin môn học ở trên được giữ theo nội dung nhóm cung cấp. Phạm vi kỹ thuật trong file đặc tả hiện tại lại là một ứng dụng Android với Java/XML và backend realtime; nhóm nên thống nhất lại cách trình bày nếu cần thể hiện đúng yêu cầu môn học.

## Tài liệu liên quan

- [PHASE.md](PHASE.md): các phase đề xuất, thứ tự phụ thuộc và tiêu chí hoàn thành.
- [Dac-ta-do-an.csv](Dac-ta-do-an.csv): file đặc tả chức năng và phần mềm gốc.

## Đóng góp và cập nhật

Khi bắt đầu triển khai, nên cập nhật README theo các mốc sau:

1. Thêm source code và cấu trúc thư mục thực tế.
2. Bổ sung yêu cầu môi trường, biến môi trường và lệnh build/run.
3. Ghi rõ backend framework, database và cách cấu hình các dịch vụ bên ngoài.
4. Đổi trạng thái từng module trong [PHASE.md](PHASE.md) sau khi có code, test và bản demo tương ứng.
