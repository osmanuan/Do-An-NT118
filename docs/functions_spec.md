# 📱 ĐẶC TẢ GIAO DIỆN & LUỒNG CHỨC NĂNG CÁC PHÂN HỆ (APP STUDY-Y)
> **Dự án:** Ứng dụng hỗ trợ học tập Study-Y (Android - Java)
> **Tài liệu tham chiếu:** Chi tiết cấu trúc giao diện XML, ánh xạ View ID và luồng xử lý tương tác ViewModel/Backend cho 10 phân hệ chức năng.

## 📑 MỤC LỤC TỔNG QUAN

- **[[S03] - Phân hệ Thư viện & Học Flashcard (Flashcard Study & Library)](#module-s03)**
  - [`[s03]` Màn hình Thư viện Flashcard](#s03)
  - [`[s03_base]` Bộ lọc & Sắp xếp Thư viện Flashcard](#s03_base)
  - [`[s03_card_back/front]` Hai mặt Thẻ Flashcard](#s03_card_back_front)
  - [`[s03_card_base]` Màn hình Luyện học Flashcard](#s03_card_base)
  - [`[s03_create]` Màn hình Tạo bộ Flashcard](#s03_create)
  - [`[s03_import]` Màn hình Nhập Flashcard từ Tệp / URL](#s03_import)
  - [`[s03_mine]` Container Bộ thẻ cá nhân](#s03_mine)
  - [`[s03_all]` Container Tất cả bộ thẻ](#s03_all)
  - [`[s03_result]` Màn hình Kết quả học Flashcard](#s03_result)
- **[[S04] - Phân hệ Đề thi & Bài kiểm tra (Tests & Quizzes)](#module-s04)**
  - [`[s04]` Danh sách thẻ đề thi](#s04)
  - [`[s04_base]` Màn hình cơ sở danh sách bài kiểm tra](#s04_base)
  - [`[s04_bookmarked]` Danh sách câu hỏi đã lưu](#s04_bookmarked)
  - [`[s04_details]` Màn hình Chi tiết đề thi](#s04_details)
  - [`[s04_edit]` Chỉnh sửa bài kiểm tra](#s04_edit)
  - [`[s04_enter_manual]` Soạn câu hỏi thủ công](#s04_enter_manual)
  - [`[s04_enter_questions]` Nhập tệp câu hỏi & Ánh xạ](#s04_enter_questions)
  - [`[s04_question_lists]` Sơ đồ câu hỏi](#s04_question_lists)
  - [`[s04_question_manual]` Item thẻ câu hỏi thủ công](#s04_question_manual)
  - [`[s04_results]` Kết quả bài kiểm tra](#s04_results)
  - [`[s04_review_wrong]` Xem lại các câu sai](#s04_review_wrong)
  - [`[s04_settings]` Cài đặt bài kiểm tra](#s04_settings)
  - [`[s04_taking]` Màn hình Đang làm bài thi](#s04_taking)
- **[[S05] - Phân hệ Phòng học & Nhóm học tập (Group Rooms)](#module-s05)**
  - [`[s05]` Màn hình Danh sách phòng học](#s05)
  - [`[s05_blocks]` Màn hình Danh sách chặn](#s05_blocks)
  - [`[s05_create]` Màn hình Tạo nhóm](#s05_create)
  - [`[s05_details]` Màn hình Chi tiết phòng học](#s05_details)
  - [`[s05_join_pass]` Màn hình Tham gia phòng bằng mật khẩu](#s05_join_pass)
  - [`[s05_members]` Màn hình Thành viên nhóm](#s05_members)
  - [`[s05_my_groups]` Layout Danh sách nhóm của tôi](#s05_my_groups)
  - [`[s05_discover]` Layout Danh sách nhóm khám phá](#s05_discover)
- **[[S06] - Phân hệ Lịch học tập & Sự kiện (Calendar & Events)](#module-s06)**
  - [`[s06_adjust]` Màn hình Điều chỉnh & Xóa sự kiện](#s06_adjust)
  - [`[s06_create]` Màn hình Tạo sự kiện mới](#s06_create)
  - [`[s06_events]` Màn hình Lịch chính & Danh sách sự kiện](#s06_events)
  - [`[s06_recurrence]` Màn hình Cấu hình Lặp lại Lịch](#s06_recurrence)
- **[[S07] - Phân hệ Nhiệm vụ & Mục tiêu học tập (Mission & Goals)](#module-s07)**
  - [`[s07_goals]` Màn hình / Bottom Sheet Thiết lập Mục tiêu](#s07_goals)
- **[[S09] - Phân hệ Trạng thái & Thành viên hoạt động (Member State & Info)](#module-s09)**
  - [`[s09_member_info]` Màn hình Thông tin chi tiết thành viên](#s09_member_info)
  - [`[s09_state_member]` Màn hình Danh sách thành viên online](#s09_state_member)
- **[[S10] - Phân hệ Thống kê Thời gian & Xếp hạng Học tập (Study Statistics & Ranking)](#module-s10)**
  - [`[s10_total_time]` Màn hình Thống kê Tổng thời gian học tập](#s10_total_time)
  - [`[s10_distribution]` Màn hình Phân bổ thời gian học tập 24h](#s10_distribution)
  - [`[s10_average]` Màn hình Thời gian học trung bình](#s10_average)
  - [`[s10_flashcard]` Màn hình Thống kê Flashcard](#s10_flashcard)
  - [`[s10_test]` Màn hình Thống kê Kết quả Luyện đề](#s10_test)
  - [`[s10_ranking]` Màn hình Bảng xếp hạng Nhóm học tập](#s10_ranking)
- **[[S11] - Phân hệ Kênh trò chuyện & Tin nhắn (Group Chat & Messages)](#module-s11)**
  - [`[s11_message_chat]` Màn hình Kênh chat cuộc trò chuyện](#s11_message_chat)
  - [`[s11_message_reply]` Màn hình Trả lời & Thao tác tin nhắn](#s11_message_reply)
- **[[S12] - Phân hệ Cuộc gọi trực tuyến & Thiết bị (Meeting Room & Devices)](#module-s12)**
  - [`[s12_meeting]` Màn hình Cuộc gọi & Cấu hình thiết bị](#s12_meeting)
- **[[S13] - Phân hệ Cài đặt Thông báo & Chế độ học (Notifications Center & Settings)](#module-s13)**
  - [`[s13_notifications]` Trung tâm & Chỉnh sửa Cài đặt Thông báo](#s13_notifications)

---

<a id="module-s03"></a>
# [S03] Phân hệ Thư viện & Học Flashcard (Flashcard Study & Library)

<a id="s03"></a>
## [s03] Màn hình Thư viện Flashcard

- **File nguồn:** `FlashcardLibFragment.java`
- **Layout liên quan:** `s03_flashcard_base_fragment.xml`
- **Chức năng chính:** Màn hình trung tâm quản lý thư viện flashcard, hỗ trợ tìm kiếm từ khóa, phân loại bộ thẻ, sắp xếp và tạo bộ flashcard mới.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Tiêu đề `tv_flashcard_title` ("Thư viện flashcard"), Phụ đề `tv_flashcard_subtitle` ("Tự học flashcard") và Avatar đại diện `fl_flashcard_avatar`.
  - **Ô tìm kiếm (`et_flashcard_search`):** Cho phép nhập từ khóa để lọc danh sách bộ flashcard (hint: "Tìm bộ flashcard...").
  - **Tab phân loại Chip (`ll_flashcard_filter_chips`):**
    - **`btn_flashcard_filter_all`:** Tab "Tất cả" (hiển thị layout `inc_flashcard_all_item`).
    - **`btn_flashcard_filter_mine`:** Tab "Bộ thẻ của tôi" (hiển thị layout `inc_flashcard_mine_item`).
  - **Tiêu đề mục & Nút Sắp xếp (`rl_flashcard_section_title`):**
    - **Nút "Sắp xếp" (`btn_flashcard_sort`):** Mở menu dropdown `ll_flashcard_sort_menu` với 4 tùy chọn `CheckBox`:
    - **a. `cb_flashcard_sort_az`:** Tên từ A → Z
    - **b. `cb_flashcard_sort_za`:** Tên từ Z → A
    - **c. `cb_flashcard_sort_newest`:** Mới nhất → Cũ nhất
    - **d. `cb_flashcard_sort_oldest`:** Cũ nhất → Mới nhất
  - **Nút CTA đáy:** `btn_flashcard_create_set` ("Tạo bộ flashcard") điều hướng sang màn hình Tạo bộ thẻ (`s03_flashcard_create_fragment`).

---

<a id="s03_base"></a>
## [s03_base] Bộ lọc & Sắp xếp Thư viện Flashcard

- **Layout liên quan:** `s03_flashcard_base_fragment.xml`
- **Chức năng chính:** Điều phối việc lọc dữ liệu tìm kiếm, chuyển đổi tab giữa bộ thẻ cá nhân và tất cả bộ thẻ, đồng thời xử lý logic sắp xếp danh sách theo tiêu chí người dùng chọn.

### Chi tiết thành phần & Luồng xử lý:

  - Lấy từ khóa từ `et_flashcard_search` để tìm kiếm theo tên hoặc mô tả bộ thẻ.
  - Khi chọn Tab "Tất cả", bật hiển thị container `inc_flashcard_all_item` và ẩn `inc_flashcard_mine_item`.
  - Khi chọn Tab "Bộ thẻ của tôi", bật hiển thị container `inc_flashcard_mine_item` và ẩn `inc_flashcard_all_item`.
  - Khi thay đổi `CheckBox` trong `ll_flashcard_sort_menu`, gửi tín hiệu sắp xếp danh sách tương ứng về `ViewModel`.

---

<a id="s03_card_back_front"></a>
## [s03_card_back/front] Hai mặt Thẻ Flashcard

- **Layout liên quan:** `s03_flashcard_card_front_item.xml`, `s03_flashcard_card_back_item.xml`
- **Chức năng chính:** Lấy dữ liệu chi tiết của thẻ flashcard hiện tại (thuật ngữ, hình ảnh minh họa, định nghĩa/nghĩa của từ) và hiển thị tương ứng theo mặt thẻ đang lật.

### Chi tiết thành phần & Luồng xử lý:

  - **Mặt trước (`s03_flashcard_card_front_item.xml`):**
    - **`tv_flashcard_term_text`:** Lấy thuật ngữ / từ vựng cần học của thẻ hiện tại.
    - **`iv_flashcard_illustration`:** Lấy ảnh minh họa trực quan cho mặt trước.
    - **Nút "Lật thẻ" (`btn_flashcard_flip`):** Thực hiện lật sang mặt sau để xem đáp án.
    - **Nút "Thẻ tiếp theo" (`btn_flashcard_next`):** Bỏ qua hoặc chuyển sang thẻ tiếp theo.
  - **Mặt sau (`s03_flashcard_card_back_item.xml`):**
    - **`tv_flashcard_term_text`:** Tên thuật ngữ gốc.
    - **`tv_flashcard_definition_text`:** Lấy nội dung định nghĩa / giải nghĩa của thuật ngữ.
    - **`iv_flashcard_image`:** Ảnh minh họa chi tiết của mặt sau.
    - **Nút "Cần ôn lại" (`btn_flashcard_rate_again`):** Đánh dấu thẻ chưa thuộc, lưu vào danh sách thẻ cần luyện lại.
    - **Nút "Đã thuộc" (`btn_flashcard_rate_good`):** Đánh dấu đã nhớ thẻ thành công.

---

<a id="s03_card_base"></a>
## [s03_card_base] Màn hình Luyện học Flashcard

- **File nguồn:** `FlashcardCardFragment.java`
- **Layout liên quan:** `s03_flashcard_card_base_fragment.xml`
- **Chức năng chính:** Lấy dữ liệu tổng số lượng thẻ trong bộ flashcard và toàn bộ dữ liệu các thẻ con, quản lý luồng lật thẻ 3D và theo dõi tiến độ học.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:**
    - Nút Back (`btn_back`).
    - **Badge vị trí thẻ (`tv_flashcard_progress_badge`):** Lấy tổng số lượng thẻ và chỉ số thẻ hiện tại (ví dụ: "THẺ 01 / 40").
    - **Nút Quay lại thẻ trước (`btn_flashcard_previous_card`):** Cho phép quay lại thẻ vừa học.
  - **Khung hiển thị thẻ (`fl_flashcard_content`):** Chứa hai view nhúng layout_card_front và layout_card_back, xử lý hiệu ứng xoay 180 độ (flip animation) mượt mà khi người dùng tương tác.

---

<a id="s03_create"></a>
## [s03_create] Màn hình Tạo bộ Flashcard

- **File nguồn:** `FlashcardCreateFragment.java`
- **Layout liên quan:** `s03_flashcard_create_fragment.xml`
- **Chức năng chính:** Thu thập thông tin tên bộ thẻ, mô tả và danh sách các thẻ con (thuật ngữ, định nghĩa, hình ảnh đính kèm), gửi dữ liệu bộ thẻ mới tạo về `ViewModel`/`Repository`.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_flashcard_title` ("Tạo bộ flashcard").
  - **Thông tin bộ thẻ:**
    - Tên bộ flashcard (`et_flashcard_set_name`, hint: "Nhập tên bộ flashcard...").
    - Mô tả bộ flashcard (`et_flashcard_description`, hint: "Nhập mô tả bộ flashcard...").
  - **Danh sách các thẻ nhập động (`ll_flashcard_container`):**
    - Ô nhập Thuật ngữ mặt trước (`et_flashcard_term_X`) + Nút đính kèm ảnh mặt trước (`btn_flashcard_image_front_X`).
    - Ô nhập Định nghĩa mặt sau (`et_flashcard_definition_X`) + Nút đính kèm ảnh mặt sau (`btn_flashcard_image_back_X`).
    - Nút xóa thẻ (`btn_flashcard_delete_card_X`).
  - **Các nút thao tác ở đáy:**
    - **Nút "Nhập" (`btn_flashcard_import`):** Mở giao diện nhập tệp `s03_import`.
    - **Nút "Thêm flashcard" (`btn_flashcard_add_card`):** Chèn thêm một item thẻ trống vào danh sách.
    - **Nút "Tạo bộ flashcard" (`btn_flashcard_save`):** Kiểm tra tính hợp lệ dữ liệu và gửi toàn bộ thông tin bộ thẻ về `ViewModel` để khởi tạo.

---

<a id="s03_import"></a>
## [s03_import] Màn hình Nhập Flashcard từ Tệp / URL

- **File nguồn:** `FlashcardImportFragment.java`
- **Layout liên quan:** `s03_flashcard_import_fragment.xml`
- **Chức năng chính:** Gửi đường dẫn tệp (file URL) hoặc tệp tin đính kèm từ thiết bị tới `ViewModel` để tự động trích xuất và phân tích thành bộ thẻ flashcard.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_flashcard_title` ("Nhập bộ flashcard").
  - **Khung chọn / Tải tệp (`cl_flashcard_upload_card`):** Nhấn vào icon/thẻ upload để chọn tệp hoặc dán URL đường dẫn tệp dữ liệu.
  - **Hướng dẫn định dạng chấp nhận:**
    - Thẻ hướng dẫn tệp văn bản TXT / MD (`cl_flashcard_guide_txt_md`).
    - Thẻ hướng dẫn tệp bảng tính CSV / XLSX (`cl_flashcard_guide_csv_xlsx`).
    - Thẻ hướng dẫn tệp ảnh thẻ Flashcard (`cl_flashcard_guide_image`).
  - Gửi file URL / dữ liệu tệp được chọn về `ViewModel` để tiến hành đọc dữ liệu và đổ vào danh sách thẻ.

---

<a id="s03_mine"></a>
## [s03_mine] Container Bộ thẻ cá nhân

- **Layout liên quan:** `s03_flashcard_mine_item.xml`
- **Chức năng chính:** Lấy dữ liệu danh sách tất cả các bộ flashcard do chính tài khoản người dùng hiện tại tự tạo và sở hữu.

### Chi tiết thành phần & Luồng xử lý:

  - Khung cuộn `sv_flashcard_mine_content` chứa danh sách dạng cột `ll_flashcard_set_list_mine`.
  - Nạp và hiển thị danh sách các thẻ bộ flashcard cá nhân thông qua layout `v_flashcard_set_item_mine` (`s03_flashcard_set_item.xml`).

---

<a id="s03_all"></a>
## [s03_all] Container Tất cả bộ thẻ

- **Layout liên quan:** `s03_flashcard_all_item.xml`
- **Chức năng chính:** Lấy dữ liệu tổng hợp bao gồm các bộ flashcard của cá nhân người dùng và các bộ flashcard công khai/được chia sẻ từ cộng đồng.

### Chi tiết thành phần & Luồng xử lý:

  - Khung cuộn `sv_flashcard_all_content` chứa danh sách dạng cột `ll_flashcard_set_list_all`.
  - Nạp và hiển thị toàn bộ danh sách thẻ bộ flashcard công khai + cá nhân qua layout `v_flashcard_set_item_all` (`s03_flashcard_set_item.xml`).

---

<a id="s03_result"></a>
## [s03_result] Màn hình Kết quả học Flashcard

- **Layout liên quan:** `s03_flashcard_results_fragment.xml`
- **Chức năng chính:** Lấy dữ liệu tiến độ thời gian học, tổng số thẻ cần ôn lại và số thẻ đã thuộc thành công sau khi kết thúc lượt học.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_flashcard_results_title` ("Kết quả").
  - **Vòng tròn tỉ lệ ghi nhớ:** `iv_flashcard_score_ring` kết hợp `tv_flashcard_score_percentage` hiển thị tỉ lệ phần trăm hoàn thành (ví dụ: "84%").
  - **Thẻ thống kê chi tiết:**
    - **a. Số thẻ đã thuộc (`cl_flashcard_mastered_card`):** Lấy dữ liệu số thẻ đã ghi nhớ thành công (`tv_flashcard_mastered_count_value`, ví dụ: "42 / 50 thẻ · 84%").
    - **b. Số thẻ cần ôn lại (`cl_flashcard_review_card`):** Lấy dữ liệu số thẻ chưa thuộc cần xem lại (`tv_flashcard_review_count_value`, ví dụ: "8 / 50 thẻ · 16%").
    - **c. Thời gian học (`cl_flashcard_duration_card`):** Lấy dữ liệu thời gian luyện tập thực tế (`tv_flashcard_duration_value`, ví dụ: "31 phút 26 giây").
  - **Các nút thao tác ở đáy (`ll_flashcard_bottom_actions`):**
    - **Nút "Làm lại các thẻ cần ôn lại" (`btn_flashcard_review_wrong`):** Chỉ bắt đầu lại lượt học cho danh sách các thẻ đánh dấu "Cần ôn lại".
    - **Nút "Làm lại" (`btn_flashcard_retake`):** Bắt đầu lại lượt học mới cho toàn bộ bộ thẻ từ đầu.

---

<a id="module-s04"></a>
# [S04] Phân hệ Đề thi & Bài kiểm tra (Tests & Quizzes)

<a id="s04"></a>
## [s04] Danh sách thẻ đề thi

- **Layout liên quan:** `s04_test_box_item.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Mỗi thẻ đề kiểm tra (`btn_test_box_root`) được dùng chung để hiển thị thông tin bài kiểm tra trong 3 tab: Khám phá (`s04_test_explore_tab_page`), Đề của tôi (`s04_test_my_tests_tab_page`), và Đã làm (`s04_test_completed_tab_page`).
  - **Bao gồm:** Thanh vạch màu chỉ thị (`v_test_item`), Tên bài kiểm tra (`tv_test_item`), Mô tả bài kiểm tra (`tv_test_item_2`), và nút Chia sẻ (`btn_test_share`).

---

<a id="s04_base"></a>
## [s04_base] Màn hình cơ sở danh sách bài kiểm tra

- **File nguồn:** `TestExploreFragment.java`, `TestMyTestsFragment.java`, `TestCompletedFragment.java`
- **Layout liên quan:** `s04_test_base_fragment.xml`, `s04_test_explore_tab_page.xml`, `s04_test_my_tests_tab_page.xml`, `s04_test_completed_tab_page.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Gồm Header cố định (Avatar cá nhân `iv_test_settings`, tiêu đề `tv_test_explore_tests`, phụ đề `tv_test_search_test`).
  - Ô tìm kiếm bài kiểm tra theo tên hoặc mã đề (`et_test_test_search_2`).
  - Thanh tab chuyển đổi 3 chế độ danh sách (`ll_test_filter_tabs`):
    - **a. Khám phá (`tv_test_explore_2`):** Hiển thị các bài kiểm tra mới được đề xuất (`s04_test_explore_tab_page`).
    - **b. Bài của tôi (`btn_test_my_tests_2`):** Hiển thị danh sách đề thi do người dùng tự tạo (`s04_test_my_tests_tab_page`) kèm nút CTA "Tạo bộ kiểm tra" (`btn_test_create_test`).
    - **c. Đã làm (`btn_test_completed_4`):** Hiển thị các đề đã hoàn thành cùng kết quả trước đó (`s04_test_completed_tab_page`).
  - Khi bấm switch giữa các tab, layout quản lý hiển thị các vùng `FrameLayout` (`fl_test_content`) bằng visibility tương ứng (visible / gone).

---

<a id="s04_bookmarked"></a>
## [s04_bookmarked] Danh sách câu hỏi đã lưu

- **File nguồn:** `TestBookmarkedFragment.java`
- **Layout liên quan:** `s04_test_bookmarked_fragment.xml`, `s04_test_bookmarked_item.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Nút quay lại (`btn_back`).
  - Nhận tổng số câu hỏi đã đánh dấu và hiển thị badge thống kê (ví dụ: `tv_test_bookmarked_count` -> "☆ 4 CÂU ĐÁNH DẤU").
  - Hiển thị danh sách câu hỏi đã bookmark (`ll_test_bookmarked_list`) bằng các thẻ item `s04_test_bookmarked_item` (gồm chỉ thị màu cam `v_test_bookmarked_bar`, tiêu đề câu `tv_test_bookmarked_title`, mô tả nội dung/trạng thái `tv_test_bookmarked_subtitle` và nút chuyển tiếp `iv_test_next`).
  - Nếu danh sách trống, hiển thị thông báo `tv_test_empty_bookmarked`.
  - Nút CTA bên dưới `btn_test_review_back` ("Quay lại màn hình kết quả") điều hướng trở về màn hình `s04_results`.

---

<a id="s04_details"></a>
## [s04_details] Màn hình Chi tiết đề thi

- **File nguồn:** `TestDetailsFragment.java`
- **Layout liên quan:** `s04_test_details_fragment.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Nút đóng/quay lại (`btn_back`).
  - **Nhận và hiển thị thông tin bài kiểm tra:**
    - Tên đề kiểm tra (`tv_test_title` - ví dụ: "Cơ sở dữ liệu SQL").
    - Thông tin tổng quan metadata (`tv_test_description` - bao gồm: số lượng câu hỏi, thời gian làm bài, mã đề/nhóm học).
  - Nút CTA chính `btn_test_start` ("Bắt đầu làm") để bắt đầu vào màn hình làm bài (`s04_taking`).

---

<a id="s04_edit"></a>
## [s04_edit] Chỉnh sửa bài kiểm tra

- **File nguồn:** `TestEditSettingsFragment.java`
- **Layout liên quan:** `s04_test_edit_settings_fragment.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Header bao gồm nút Quay lại (`btn_back`) và nút "Lưu" (`btn_test_save`) để gửi dữ liệu chỉnh sửa cập nhật sang `ViewModel`/Settings.
  - Cho phép chỉnh sửa thông tin chung bài thi:
    - Tên bộ kiểm tra (`et_test_test_computer_test`).
    - Thời gian làm bài (`et_test_test_duration_value`).
    - Mô tả bài kiểm tra (`et_test_test_group_review`).
  - **Danh mục chỉnh sửa câu hỏi:** Card mẫu câu hỏi đầu tiên (`cl_test_question_options_card` / `tv_test_router_function`).
  - **Cấu hình tùy chọn làm bài:**
    - Switch Xáo trộn câu hỏi (`sw_test_shuffle_questions`).
    - Switch Xáo trộn đáp án (`sw_test_shuffle_answers`).
    - Switch Hiện kết quả sau khi nộp (`sw_test_show_results`).
  - Hiển thị trạng thái số câu bản nháp (`tv_test_draft_questions`) và nút "Xuất bản bộ kiểm tra" (`btn_test_publish_test`).

---

<a id="s04_enter_manual"></a>
## [s04_enter_manual] Soạn câu hỏi thủ công

- **File nguồn:** `TestEnterManualFragment.java`
- **Layout liên quan:** `s04_test_enter_manual_fragment.xml`, `s04_test_question_manual_item.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Quản lý danh sách soạn thảo câu hỏi dạng danh sách động (`ll_test_questions_container`).
  - **Floating Action Bar ở góc dưới:**
    - Nút `btn_test_add_question` (dấu cộng): Thêm thẻ câu hỏi thủ công mới vào danh sách.
    - **Nút `btn_test_luu`:** Lưu toàn bộ danh sách các câu hỏi đã tạo và chuyển tiếp sang màn hình danh sách câu hỏi (`s04_enter_questions`).

---

<a id="s04_enter_questions"></a>
## [s04_enter_questions] Nhập tệp câu hỏi & Ánh xạ

- **File nguồn:** `TestEnterQuestionsFragment.java`
- **Layout liên quan:** `s04_test_enter_questions_fragment.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Giao diện tải tệp dữ liệu đề thi hỗ trợ các định dạng PDF, DOCX, XLSX, CSV (`cl_test_input_box`).
  - **Thẻ tệp đã chọn (`cl_test_question_mapping_card`):** Hiển thị tên file (`tv_test_question_mapping_title`), số câu nhận diện được (`tv_test_question_mapping_subtitle`), và biểu tượng xác nhận (`tv_test_value`).
  - Vùng kiểm tra/cấu hình ánh xạ cột dữ liệu (`et_test_question_mapping`).
  - **Chuyển hướng:**
    - Nút `btn_test_manual_questions_2` ("Soạn câu hỏi thủ công") -> mở màn hình `s04_enter_manual`.
    - Nút `btn_test_continue` ("Tiếp tục") -> tiến hành lưu tệp/dữ liệu đã nhập.

---

<a id="s04_question_lists"></a>
## [s04_question_lists] Sơ đồ câu hỏi

- **File nguồn:** `TestQuestionListFragment.java`, `QuestionGridAdapter.java`
- **Layout liên quan:** `s04_test_question_list_fragment.xml`, `s04_test_small_box_item.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Hiển thị tổng tiến độ câu hỏi (ví dụ: `tv_test_progress` -> "Tiến độ: 12 / 50").
  - **Thanh chú thích 3 trạng thái (`ll_test_legend_pills`):**
    - Đã làm (`tv_test_finish` - nền xanh Mint, chữ xanh).
    - Chưa làm (`tv_test_unfinished` - nền trắng, chữ xám).
    - Đánh dấu (`tv_test_mark` - nền cam nhạt, chữ cam).
  - Sử dụng `RecyclerView` với `GridLayoutManager` (5 cột) kết hợp QuestionGridAdapter để render danh sách các ô số thứ tự câu hỏi (`s04_test_small_box_item`). Trạng thái của từng ô được đổi màu động đúng với dữ liệu làm bài.
  - Nút CTA `btn_test_back_to_test` ("Quay lại bài đang làm") để chuyển về màn hình `s04_taking`.

---

<a id="s04_question_manual"></a>
## [s04_question_manual] Item thẻ câu hỏi thủ công

- **Layout liên quan:** `s04_test_question_manual_item.xml`

### Chi tiết thành phần & Luồng xử lý:

  - **Thẻ nhập liệu cho từng câu hỏi độc lập:**
    - **Header:** Số thứ tự câu hỏi (`tv_test_index`), Loại câu hỏi (`tv_test_type`), Nút xóa câu hỏi (`btn_test_delete_question`).
    - Ô nhập Tiêu đề/Nội dung câu hỏi (`et_test_title`).
    - 4 dòng nhập đáp án A, B, C, D (`et_test_choice_a` .. `et_test_choice_d`).
    - Mỗi dòng đáp án kèm `CheckBox` (`cb_test_choice_a` .. `cb_test_choice_d`) để người dùng đánh dấu chọn đáp án đúng.
    - Dòng ghi chú hiển thị đáp án đúng đã chọn (`tv_test_correct_answer_note` - ví dụ: "Đáp án đúng: B").

---

<a id="s04_results"></a>
## [s04_results] Kết quả bài kiểm tra

- **File nguồn:** `TestResultsFragment.java`
- **Layout liên quan:** `s04_test_results_fragment.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Đồ họa vòng tròn kết quả (`iv_test_score_ring`) kèm phần trăm điểm số tính toán (`tv_test_score_percentage` - ví dụ: "84%").
  - Tiêu đề thông báo hoàn thành (`tv_test_completion`).
  - **3 thẻ thống kê chi tiết:**
    - **a. Số câu đúng (`cl_test_correct_count_card`):** Hiển thị số câu đúng và tỷ lệ % (`tv_test_correct_count_value` - ví dụ: "42 / 50 câu · 84%").
    - **b. Số câu sai (`cl_test_incorrect_count_card`):** Hiển thị số câu làm sai và tỷ lệ % (`tv_test_incorrect_count_value` - ví dụ: "8 / 50 câu · 16%").
    - **c. Thời gian làm bài (`cl_test_duration_card`):** Tổng thời gian đã thực hiện bài thi (`tv_test_duration_value` - ví dụ: "31 phút 26 giây").
  - **3 nút điều hướng xử lý sau khi thi:**
    - **`btn_test_review_wrong`:** Mở màn hình xem lại các câu sai (`s04_review_wrong`).
    - **`btn_test_review_bookmarked`:** Mở màn hình xem lại các câu đã đánh dấu (`s04_bookmarked`).
    - **`btn_test_retake_test`:** Thực hiện làm lại bài kiểm tra từ đầu.

---

<a id="s04_review_wrong"></a>
## [s04_review_wrong] Xem lại các câu sai

- **File nguồn:** `TestReviewWrongFragment.java`
- **Layout liên quan:** `s04_test_review_wrong_fragment.xml`, `s04_test_wrong_item.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Nút quay lại (`btn_back`).
  - Badge thống kê tổng số câu sai cần ôn lại (`tv_test_review_count` - ví dụ: "8 CÂU CẦN ÔN LẠI").
  - Danh sách `RecyclerView` (`rv_test_wrong_list`) chứa các item `s04_test_wrong_item`, mỗi item chỉ rõ:
    - Tiêu đề & chủ đề câu hỏi (`tv_test_wrong_item_title`).
    - So sánh đáp án người dùng đã chọn vs Đáp án đúng chuẩn (`tv_test_wrong_item_details` - ví dụ: "Bạn chọn: HTTP • Đúng: SIP").
  - Nếu không có câu sai, hiển thị thông báo `tv_test_empty_wrong`.
  - Nút CTA dưới cùng `btn_test_retry_wrong` ("Làm lại các câu sai") điều hướng mở lại bài thi ở chế độ ôn luyện câu sai.

---

<a id="s04_settings"></a>
## [s04_settings] Cài đặt bài kiểm tra

- **File nguồn:** `TestSettingsFragment.java`
- **Layout liên quan:** `s04_test_settings_fragment.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Bước thiết lập 2/2 trước khi xuất bản bộ kiểm tra (`tv_test_settings_step`).
  - **Nhập thông tin cấu hình:** Tên bộ kiểm tra (`et_test_test_test_name_input`), Thời gian làm bài (`et_test_test_nhap_duration`), và Mô tả (`et_test_test_group_review_2`).
  - **Bật/Tắt các công tắc thiết lập:**
    - Xáo trộn câu hỏi (`sw_test_shuffle_questions`).
    - Xáo trộn đáp án (`sw_test_shuffle_answers`).
    - Hiện kết quả sau khi nộp (`sw_test_show_results`).
  - Nút CTA `btn_test_publish_test_2` ("Xuất bản bộ kiểm tra") lưu cấu hình và mở màn hình Chi tiết đề (`s04_details`).

---

<a id="s04_taking"></a>
## [s04_taking] Màn hình Đang làm bài thi

- **File nguồn:** `TestTakingFragment.java`
- **Layout liên quan:** `s04_test_taking_fragment.xml`, `s04_test_exit_dialog.xml`

### Chi tiết thành phần & Luồng xử lý:

  - Nút quay lại/thoát (`btn_back`) kích hoạt Dialog cảnh báo thoát bài `s04_test_exit_dialog.xml` (gồm `tv_test_exit_warning`, nút "Tiếp tục làm bài" `btn_test_continue_lam_bai` và "Thoát bài" `btn_test_thoat_bai`).
  - **Header tiến độ & thời gian:**
    - Đếm số câu hỏi hiện tại trên tổng số (`tv_test_question_counter` - ví dụ: "Câu 12 / 50").
    - Đồng hồ đếm ngược thời gian làm bài (`tv_test_timer` - ví dụ: "28:16").
    - Thanh tiến trình `ProgressBar` (`pb_test_progress_bar`).
  - **Vùng hiển thị câu hỏi:** Card câu hỏi (`cl_test_question_card`) gồm số thứ tự câu (`tv_test_question_number`) và nội dung câu hỏi (`tv_test_question_content`).
  - Danh sách 4 tùy chọn lựa chọn A, B, C, D (`tv_test_option_a` .. `tv_test_option_d`) hỗ trợ chọn đáp án.
  - Nút Đánh dấu câu hỏi (`btn_test_bookmark` -> "Đánh dấu câu hỏi").
  - **Thanh thao tác phía dưới (`ll_test_bottom_buttons`):**
    - Nút `btn_test_question_list_2` ("Danh sách câu hỏi") -> mở sơ đồ câu hỏi `s04_question_lists`.
    - Nút `btn_test_tiep_theo` ("Tiếp theo →") -> chuyển tới câu hỏi tiếp theo hoặc nộp bài.

---

<a id="module-s05"></a>
# [S05] Phân hệ Phòng học & Nhóm học tập (Group Rooms)

<a id="s05"></a>
## [s05] Màn hình Danh sách phòng học

- **File nguồn:** `GroupRoomsFragment.java`
- **Layout liên quan:** `s05_group_rooms_fragment.xml`
- **Chức năng chính:** Màn hình trung tâm quản lý và hiển thị danh sách tất cả phòng học/nhóm học tập.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Hiển thị tiêu đề `tv_group_title` ("Danh sách phòng học"), phụ đề `tv_group_subtitle` ("Nhóm chat và phòng học") và nút Avatar cá nhân `btn_group_avatar`.
  - **Ô tìm kiếm (`et_group_search`):** Cho phép người dùng nhập từ khóa để tìm kiếm nhanh nhóm/phòng học ("Tìm phòng học, nhóm...").
  - **Thanh lọc Tab / Filter Chips (`ll_group_filter_chips`):**
    - **Nút "Phòng của tôi" (`btn_group_filter_my_rooms`):** Chuyển nội dung sang danh sách nhóm người dùng đã tham gia (`inc_group_my_groups` / `s05_group_my_groups_item`).
    - **Nút "Khám phá" (`btn_group_filter_explore`):** Chuyển sang danh sách các nhóm công khai khả dụng trên hệ thống (`inc_group_discover` / `s05_group_discover_item`).
  - **Mục tiêu đề & Nút Sắp xếp (`rl_group_section_title`):**
    - **Nút "Sắp xếp" (`btn_group_sort`):** Bật/tắt menu xổ xuống (`ll_group_sort_menu`) với 6 tùy chọn checkbox:
    - **a. `cb_group_sort_az`:** Tên từ A → Z
    - **b. `cb_group_sort_za`:** Tên từ Z → A
    - **c. `cb_group_sort_newest`:** Mới nhất → Cũ nhất
    - **d. `cb_group_sort_oldest`:** Cũ nhất → Mới nhất
    - **e. `cb_group_sort_most`:** Nhiều nhất → Ít nhất (thời gian học trung bình/số thành viên)
    - **f. `cb_group_sort_least`:** Ít nhất → Nhiều nhất
  - Nút Action chính (CTA): `btn_group_create_room` ("Tạo phòng học mới") nằm cố định ở đáy màn hình, bấm vào để điều hướng sang màn hình Tạo nhóm (`s05_group_create_fragment`).

---

<a id="s05_blocks"></a>
## [s05_blocks] Màn hình Danh sách chặn

- **File nguồn:** `GroupBlocksFragment.java`
- **Layout liên quan:** `s05_group_blocks_fragment.xml`
- **Chức năng chính:** Lấy và hiển thị danh sách các thành viên đã bị chặn khỏi nhóm học tập.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_group_title` ("Danh sách chặn"), Phụ đề `tv_group_subtitle` ("Danh sách những người bị chặn khỏi nhóm").
  - **Danh sách người bị chặn (`ll_group_blocks_container`):** Lấy dữ liệu danh sách thành viên bị chặn và đổ vào danh sách cuộn sử dụng layout thẻ `s05_group_member_box_item` (hiển thị tên người dùng và nút `btn_group_member_more` để thực hiện bỏ chặn hoặc xem tùy chọn).
  - **Trạng thái rỗng (`tv_group_empty_text`):** Hiển thị văn bản "Hiện tại chưa có ai bị chặn khỏi nhóm." khi danh sách bị chặn trống.

---

<a id="s05_create"></a>
## [s05_create] Màn hình Tạo nhóm

- **File nguồn:** `GroupCreateFragment.java`
- **Layout liên quan:** `s05_group_create_fragment.xml`
- **Chức năng chính:** Thu thập dữ liệu thông tin nhóm mới và gửi dữ liệu về `ViewModel`/Backend để khởi tạo nhóm.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_group_title` ("Tạo nhóm"), Phụ đề `tv_group_subtitle` ("Chỉnh sửa thông tin khi tạo nhóm").
  - **Form nhập liệu:**
    - **a. Tên nhóm (`et_group_name`):** Ô nhập tên nhóm (hint: "Nhập tên nhóm...").
    - **b. Mô tả nhóm (`et_group_description`):** Ô nhập mô tả mục tiêu nhóm (hint: "Nhập mô tả nhóm...").
    - **c.** Loại nhóm (Group Type):
    - `btn_group_type_study` ("Nhóm học tập"): Nhóm cố định cho mọi người cùng tương tác, so sánh thành tích và thời gian học.
    - `btn_group_type_room` ("Phòng học"): Tạo cuộc gọi/phòng họp nhanh tạm thời không lưu vào danh sách phòng.
    - **d. Số thành viên tối đa (`et_group_max_members`):**
    - Giá trị mặc định ban đầu là 100.
    - Cho phép người dùng gõ số lượng thành viên tối đa mong muốn (cập nhật động theo giá trị nhập).
    - **e.** Mật khẩu nhóm (`et_group_password` & `cb_group_password`):
    - Checkbox `cb_group_password` ("Tạo nhóm cùng với mật khẩu"): Mặc định chưa chọn (checked = false).
    - **Quy tắc hiển thị ô mật khẩu (`et_group_password`):** Chỉ khi người dùng đánh dấu tick vào Checkbox `cb_group_password` thì ô nhập mật khẩu mới chuyển sang nền màu trắng và cho phép click/nhập văn bản. Khi chưa tick, ô mật khẩu bị vô hiệu hóa (disabled/read-only).
  - **Nút Tạo nhóm (`btn_group_create`):** Kiểm tra tính hợp lệ của dữ liệu form và đóng gói gửi dữ liệu nhóm được tạo sang `ViewModel` để xử lý khởi tạo.

---

<a id="s05_details"></a>
## [s05_details] Màn hình Chi tiết phòng học

- **File nguồn:** `GroupDetailsFragment.java`
- **Layout liên quan:** `s05_group_details_fragment.xml`
- **Chức năng chính:** Lấy và hiển thị thông tin tổng quan của nhóm, danh sách menu chức năng quản lý nhóm, chia sẻ và rời nhóm.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_group_header_title` ("Chi tiết phòng học"), Phụ đề `tv_group_header_subtitle` ("Thông tin về phòng học và tham gia vào phòng học").
  - **Thẻ tổng quan nhóm (`cl_group_overview_card`):** Displays tên nhóm (`tv_group_name`) và mô tả nhóm (`tv_group_description`).
  - Các thẻ chức năng phòng (Thông tin phòng):
    - **a. Kênh chat (`btn_group_chat`):** Mở giao diện cuộc trò chuyện của các thành viên trong nhóm.
    - **b. Thành viên trong nhóm (`btn_group_members`):** Điều hướng sang màn hình danh sách thành viên (`s05_group_members_fragment`).
    - **c. Danh sách chặn (`btn_group_blocked_list`):** Điều hướng sang màn hình người dùng bị chặn (`s05_group_blocks_fragment`).
    - **d. Chia sẻ nhóm (`btn_group_share`):** Tự động tạo và sao chép liên kết mời tham gia nhóm (https://studyy.app/join/<slug-ten-nhom>) vào bộ nhớ tạm (`Clipboard`) và hiển thị `Toast` thông báo thành công.
  - **Thanh nút bấm hành động ở đáy (`ll_group_bottom_actions`):**
    - **Nút "Tham gia" (`btn_group_join`):** Cho phép người dùng tham gia vào phòng học.
    - **Nút "Rời nhóm" (`btn_group_leave`):** Mở hộp thoại `AlertDialog` hỏi xác nhận ("Bạn có chắc muốn rời khỏi nhóm này?"). Nếu đồng ý, thực hiện rời nhóm và chuyển hướng về màn hình Danh sách phòng (`cl_group_rooms_root`).

---

<a id="s05_join_pass"></a>
## [s05_join_pass] Màn hình Tham gia phòng bằng mật khẩu

- **File nguồn:** `GroupJoinPassFragment.java`
- **Layout liên quan:** `s05_group_join_pass_fragment.xml`
- **Chức năng chính:** Lấy dữ liệu tên phòng cần vào, thu thập mật khẩu người dùng nhập và gửi mật khẩu sang `ViewModel` để xác thực tham gia nhóm.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_group_title` ("Tham gia phòng"), Phụ đề `tv_group_subtitle` ("Tham gia phòng với mật khẩu").
  - **Thông tin & Nhập liệu:**
    - **Tên phòng học (`tv_group_room_name`):** Hiển thị tên nhóm/phòng học đang yêu cầu nhập mật khẩu (ví dụ: "NT118 · Đồ án nhóm 15").
    - **Ô nhập mật khẩu (`et_group_password`):** Trường nhập khẩu bảo mật (inputType="textPassword", hint: "Nhập mật khẩu phòng...").
    - **Badge trạng thái thành viên (`tv_group_member_status`):** Hiển thị số lượng thành viên đang hoạt động (ví dụ: "4 thành viên đang học").
  - **Nút Xác nhận (`btn_group_join_confirm`):** Lấy dữ liệu mật khẩu người dùng gõ trong ô `et_group_password` và gửi sang `ViewModel` để kiểm tra tính đúng đắn trước khi cho phép vào phòng.

---

<a id="s05_members"></a>
## [s05_members] Màn hình Thành viên nhóm

- **File nguồn:** `GroupMembersFragment.java`
- **Layout liên quan:** `s05_group_members_fragment.xml`
- **Chức năng chính:** Lấy dữ liệu tổng số lượng thành viên, tên thành viên và vai trò (Chủ phòng / Thành viên) trong nhóm.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_group_title` ("Thành viên"), Phụ đề `tv_group_subtitle` ("Các thành viên hiện tại trong nhóm").
  - **Thống kê số lượng (`tv_group_member_count`):** Hiển thị tổng số thành viên hiện tại của nhóm (ví dụ: "4 thành viên hiện tại").
  - **Danh sách thành viên (`ll_group_members_list`):** Nạp và hiển thị danh sách các thành viên sử dụng layout `s05_group_member_box_item`.
  - **Chi tiết từng item thành viên (`s05_group_member_box_item`):**
    - **`tv_group_member_name`:** Tên thành viên kèm vai trò tương ứng (ví dụ: "Đoàn (Nhóm trưởng)" hoặc "Nguyên (Thành viên)").
    - **`v_group_member_indicator`:** Thanh chỉ báo màu sắc nhận diện vai trò/trạng thái online.
    - **`btn_group_member_more`:** Nút menu 3 chấm mở tùy chọn quản lý (phân quyền, chuyển nhóm trưởng, chặn hoặc xóa khỏi nhóm).

---

<a id="s05_my_groups"></a>
## [s05_my_groups] Layout Danh sách nhóm của tôi

- **Layout liên quan:** `s05_group_my_groups_item.xml`
- **Chức năng chính:** Chứa và hiển thị danh sách các nhóm/phòng học mà chính người dùng hiện tại đã tạo hoặc đã tham gia thành công.

### Chi tiết thành phần & Luồng xử lý:

  - **Danh sách nhóm (`ll_group_list`):** Danh sách dạng dọc chứa các thẻ nhóm `s05_group_set_item`.
  - **Trạng thái rỗng (`tv_group_empty_list`):** Hiển thị câu thông báo "Bạn chưa có phòng học nào hiện tại" khi người dùng chưa tham gia nhóm nào.
  - **Cấu trúc thẻ item nhóm (`s05_group_set_item.xml`):**
    - **`tv_group_set_title`:** Tên nhóm/phòng học.
    - **`tv_group_set_subtitle`:** Tóm tắt số lượng thành viên và trạng thái thiết bị (ví dụ: "5/8 thành viên · Micro & camera").
    - **`v_group_set_indicator`:** Thanh màu nổi bật bên trái thẻ.
    - **`iv_group_set_chevron`:** Icon mũi tên điều hướng sang màn hình Chi tiết phòng học (`s05_group_details_fragment`).

---

<a id="s05_discover"></a>
## [s05_discover] Layout Danh sách nhóm khám phá

- **Layout liên quan:** `s05_group_discover_item.xml`
- **Chức năng chính:** Lấy dữ liệu các nhóm/phòng học công khai có sẵn trên hệ thống, hỗ trợ nạp danh sách theo dạng Lazy Loading và sắp xếp theo các tiêu chí khác nhau.

### Chi tiết thành phần & Luồng xử lý:

  - **Danh sách khám phá (`ll_group_discover_list`):** Nạp danh sách các nhóm công khai khả dụng dưới dạng Lazy Loading (tải phân trang khi người dùng cuộn).
  - **Trạng thái rỗng (`tv_group_discover_empty_list`):** Hiển thị "Hiện chưa có phòng học nào để khám phá" khi hệ thống không có nhóm công khai nào.
  - **Sắp xếp & Dữ liệu:**
    - Mặc định hỗ trợ ưu tiên sắp xếp theo thời gian học trung bình cao nhất mà các thành viên đã dành cho nhóm ("highest amount of average time spent on the group").
    - Đồng thời tích hợp linh hoạt với bộ lọc `btn_group_sort` ở màn hình chính để sắp xếp theo tên (A-Z, Z-A), thời gian tạo (Mới nhất/Cũ nhất), hoặc quy mô thành viên.

---

<a id="module-s06"></a>
# [S06] Phân hệ Lịch học tập & Sự kiện (Calendar & Events)

<a id="s06_adjust"></a>
## [s06_adjust] Màn hình Điều chỉnh & Xóa sự kiện

- **File nguồn:** `CalendarAdjustFragment.java`
- **Layout liên quan:** `s06_calendar_adjust_fragment.xml`
- **Chức năng chính:** Lấy dữ liệu trạng thái hiện tại của sự kiện (tên, ghi chú, giờ bắt đầu/kết thúc, kiểu lặp, nhắc lịch) từ eventId, cho phép người dùng chỉnh sửa hoặc xóa và gửi dữ liệu mới về `ViewModel`/`Repository` sau khi bấm nút Lưu.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_calendar_title` ("Điều chỉnh sự kiện"), Phụ đề `tv_calendar_subtitle` ("Thay đổi hoặc xóa sự kiện").
  - **Form lấy & chỉnh sửa dữ liệu hiện tại:**
    - **a. Tên sự kiện (`et_calendar_event_name`):** Lấy tên sự kiện hiện tại và cho phép sửa (hint: "Tên sự kiện / mục tiêu...").
    - **b. Ghi chú (`et_calendar_event_note`):** Lấy nội dung ghi chú hiện tại (hint: "Thêm ghi chú...").
    - **c. Thời gian Bắt đầu & Kết thúc:**
    - **Ô `btn_calendar_start_time` (`tv_calendar_start_time_value`):** Lấy và hiển thị giờ bắt đầu (định dạng HH:mm).
    - **Ô `btn_calendar_end_time` (`tv_calendar_end_time_value`):** Lấy và hiển thị giờ kết thúc (định dạng HH:mm).
    - Nhấn vào ô thời gian sẽ mở màn hình chọn giờ (`cl_calendar_adjust_time_root`).
    - **d. Kiểu lặp lại (`btn_calendar_recurrence`):** Lấy trạng thái lặp hiện tại (`tv_calendar_recurrence_value`: Không lặp, Hàng ngày, Hàng tuần, Tùy chọn). Nhấn vào để mở màn chọn lặp (`cl_calendar_recurrence_root`).
    - **e. Nhắc lịch (`fl_calendar_reminder_card`):** Lấy cấu hình thông báo nhắc nhở (`tv_calendar_reminder_value`).
  - **Thanh nút bấm hành động ở đáy (`ll_calendar_bottom_buttons`):**
    - **Nút "Lưu" (`btn_calendar_save`):** Kiểm tra tính hợp lệ dữ liệu (tên không được để trống, giờ kết thúc phải lớn hơn giờ bắt đầu), cập nhật đối tượng CalendarEvent và gửi dữ liệu mới về CalendarRepository/`ViewModel`, hiển thị `Toast` thông báo và quay lại lịch.
    - **Nút "Xóa" (`btn_calendar_delete`):** Mở hộp thoại `AlertDialog` hỏi xác nhận ("Bạn có chắc chắn muốn xóa sự kiện này?"). Nếu đồng ý, thực hiện xóa sự kiện khỏi cơ sở dữ liệu và quay lại màn hình lịch.

---

<a id="s06_create"></a>
## [s06_create] Màn hình Tạo sự kiện mới

- **File nguồn:** `CalendarCreateEventFragment.java`
- **Layout liên quan:** `s06_calendar_create_event_fragment.xml`
- **Chức năng chính:** Thu thập thông tin sự kiện/lịch học mới do người dùng nhập từ form và gửi dữ liệu tới `ViewModel`/`Repository` để lưu sau khi tạo.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_calendar_title` ("Tạo sự kiện"), Phụ đề `tv_calendar_subtitle` ("Thêm sự kiện hoặc lịch học mới").
  - **Các trường nhập liệu:**
    - **a. Tên sự kiện (`et_calendar_event_name`):** Nhập tên sự kiện (hint: "Tên sự kiện / mục tiêu..."). Bắt buộc phải có tên.
    - **b. Ghi chú (`et_calendar_event_note`):** Nhập thông tin bổ sung (hint: "Thêm ghi chú...").
    - **c.** Thời gian bắt đầu (`fl_calendar_start_time` / `tv_calendar_start_time`): Mặc định ban đầu là 09:00.
    - **d.** Thời gian kết thúc (`fl_calendar_end_time` / `tv_calendar_end_time`): Mặc định ban đầu là 10:00.
    - **e. Kiểu lặp lại (`btn_calendar_recurrence`):** Chọn lặp Hàng ngày, Hàng tuần hoặc Tùy chọn thứ trong tuần.
    - **f. Nhắc lịch (`fl_calendar_reminder_card`):** Cài đặt thời gian nhận thông báo.
  - **Bảo toàn trạng thái nhập nháp (`SavedStateHandle`):** Lưu tự động các giá trị văn bản người dùng vừa nhập vào `SavedStateHandle` trước khi chuyển hướng sang màn chọn giờ/lặp lại để không bị mất dữ liệu khi quay về view.
  - **Nút Tạo sự kiện (`btn_calendar_save`):** Đóng gói dữ liệu tạo mới thành đối tượng CalendarEvent, gửi về CalendarRepository/`ViewModel` để lưu vào cơ sở dữ liệu và chuyển hướng quay lại màn hình Lịch (CalendarEventsFragment).

---

<a id="s06_events"></a>
## [s06_events] Màn hình Lịch chính & Danh sách sự kiện

- **File nguồn:** `CalendarEventsFragment.java`
- **Layout liên quan:** `s06_calendar_events_fragment.xml`
- **Chức năng chính:** Lấy dữ liệu lịch tổng thể gồm các ngày trong tháng, danh sách các sự kiện theo ngày được chọn, và hỗ trợ đính kèm/tải lên tệp tệp lịch URL (nếu có).

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_calendar_title` ("Lịch học tập"), Phụ đề `tv_calendar_subtitle` ("Theo dõi lịch trình và sự kiện").
  - **Thanh chuyển tháng & Xuất lịch (`ll_calendar_month_export_row`):**
    - Nút chuyển tháng trước (`btn_calendar_prev_month`) và tháng sau (`btn_calendar_next_month`).
    - Badge hiển thị Tháng/Năm (`tv_calendar_month_badge`, ví dụ: "THÁNG 11 / 2026"). Nhấn vào badge để quay nhanh về Ngày hôm nay.
    - **Nút "Xuất" (`btn_calendar_export`):** Xuất hoặc chia sẻ dữ liệu lịch.
  - Lưới ngày trong tháng (`ll_calendar_card` & `rv_calendar_days`): Lưới 7 cột (`GridLayoutManager`) hiển thị các ngày trong tháng, làm nổi bật ngày đang chọn và đánh dấu chấm các ngày có sự kiện (markedDays). Bấm vào một ngày để lấy danh sách sự kiện của ngày đó.
  - **Danh sách sự kiện theo ngày (`rv_calendar_events`):** Đổ danh sách sự kiện tương ứng với ngày đang chọn qua CalendarEventAdapter. Bấm vào một thẻ sự kiện bất kỳ để chuyển sang màn hình điều chỉnh/xóa (`s06_adjust`).
  - **Trạng thái rỗng (`tv_calendar_empty_events`):** Hiển thị câu thông báo "Hiện chưa có sự kiện nào" (nếu là hôm nay) hoặc "Ngày này chưa có sự kiện" (nếu chọn ngày khác trong quá khứ/tương lai).
  - **Thanh nút thao tác cố định ở đáy (`ll_calendar_bottom_buttons`):**
    - **Nút "Tạo sự kiện" (`btn_calendar_create_event`):** Chuyển sang màn hình Tạo sự kiện (`s06_create`) đính kèm theo dữ liệu ngày đang được chọn (`ARG_DAY_EPOCH`).
    - **Nút "Nhập lịch" (`btn_calendar_import`):** Cho phép người dùng nhập/tải lên tệp lịch từ bên ngoài và gửi đường dẫn URL tệp lịch (nếu khả dụng).

---

<a id="s06_recurrence"></a>
## [s06_recurrence] Màn hình Cấu hình Lặp lại Lịch

- **File nguồn:** `CalendarRecurrenceFragment.java`
- **Layout liên quan:** `s06_calendar_recurrence_fragment.xml`
- **Chức năng chính:** Lấy dữ liệu cấu hình lặp hiện tại của sự kiện, cho phép người dùng thay đổi chế độ/thứ trong tuần và gửi kết quả lặp mới về màn hình trước qua `SavedStateHandle`.

### Chi tiết thành phần & Luồng xử lý:

  - **Đọc dữ liệu hiện tại:** Đọc dữ liệu chế độ lặp (`ARG_RECURRENCE`) và các thứ được chọn (`ARG_WEEKDAYS`) từ arguments hoặc từ `SavedStateHandle` khi khôi phục trạng thái.
  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_calendar_recurrence_title` ("Tùy chọn lặp lại").
  - **Thẻ lịch tháng xem trước (`cl_calendar_month_card`):** Hiển thị tên tháng/năm (`tv_calendar_month_title`), nút chuyên tháng trước/sau (`btn_calendar_prev_month`, `btn_calendar_next_month`), hàng tiêu đề các thứ trong tuần (`ll_calendar_weekdays_header`) và lưới số ngày trong tháng (`rv_calendar_recurrence_days`).
  - **Tab chọn chế độ lặp (`ll_calendar_recurrence_tabs`):**
    - **`btn_calendar_tab_daily`:** Hàng ngày
    - **`btn_calendar_tab_weekly`:** Hàng tuần
    - **`btn_calendar_tab_custom`:** Tùy chọn (chỉ định thứ cụ thể)
  - **Khung chọn thứ trong tuần (`ll_calendar_weekday_card`):** 7 chip thứ từ Thứ 2 đến Chủ nhật (`btn_calendar_chip_mon` đến `btn_calendar_chip_sun`). Nhấn vào chip sẽ tự động chọn thứ và chuyển sang chế độ "Tùy chọn". Thẻ này sẽ mờ đi (alpha 0.45) khi chọn "Hàng ngày" hoặc "Hàng tuần".
  - **Nút Lưu kết quả (`btn_calendar_save_recurrence`):** Đóng gói kiểu lặp mới (`RESULT_RECURRENCE`) và danh sách mảng các thứ được chọn (`RESULT_WEEKDAYS`), truyền kết quả về previousBackStackEntry.getSavedStateHandle() rồi gọi popBackStack().

---

<a id="module-s07"></a>
# [S07] Phân hệ Nhiệm vụ & Mục tiêu học tập (Mission & Goals)

<a id="s07_goals"></a>
## [s07_goals] Màn hình / Bottom Sheet Thiết lập Mục tiêu

- **File nguồn:** `MissionGoalsFragment.java`
- **Layout liên quan:** `s07_mission_goals_sheet.xml`
- **Chức năng chính:** Lấy dữ liệu mục tiêu theo ngày/tuần được chọn, cho phép chỉnh sửa các chỉ số và cập nhật/lưu dữ liệu mục tiêu mới.

### Chi tiết thành phần & Luồng xử lý:

  - **Thanh Kéo Drag Handle (`btn_mission_drag_handle`):** Hỗ trợ thao tác vuốt kéo Bottom Sheet.
  - **Thẻ Header theo thời gian (`ll_mission_header_card`):**
    - Hiển thị tháng/năm được chọn (`btn_mission_month`, ví dụ: "THÁNG 11 / 2026").
    - **Tab chu kỳ:** Hàng ngày (`btn_mission_period_daily`) hoặc Hàng tuần (`btn_mission_period_weekly`).
    - Hàng chọn thứ trong tuần (`btn_mission_day_mon` đến `btn_mission_day_sun`) để lấy dữ liệu mục tiêu theo từng ngày cụ thể.
  - Form chỉnh sửa & cập nhật dữ liệu mục tiêu:
    - **a. Loại mục tiêu (`actv_mission_type`):** Dropdown menu chọn loại nhiệm vụ (Học Flashcard, Luyện đề Test, Thời gian tự học...).
    - **b. Số lượng mục tiêu (`et_mission_quantity`):** Ô nhập số lượng bộ thẻ / bài test cần hoàn thành.
    - **c. Thời gian mục tiêu hàng ngày (`ll_mission_daily_target_container`):** Hiển thị thời gian `tv_mission_target_time` ("00 giờ 00 phút") cùng nút tăng/giảm (`btn_mission_increase_time`, `btn_mission_decrease_time`).
    - **d. Nút mốc thời gian nhanh (`ll_mission_preset_row`):** Chọn nhanh 1h, 2h, 3h, 4h, 5h, 6h.
    - **e. Công tắc lặp lại trong ngày (`sw_mission_repeat`):** Bật/tắt chế độ lặp mục tiêu trong ngày kèm icon trợ giúp (`btn_mission_repeat_help`).
  - Danh sách mục tiêu & Trạng thái rỗng (`nsv_mission_goals_scroll`): Hiển thị danh sách các mục tiêu hiện có hoặc hiển thị `btn_mission_empty_state` ("Chưa có mục tiêu nào được thiết lập") khi ngày được chọn chưa có mục tiêu.
  - **Nút Action cập nhật:** Nút Lưu (`btn_mission_save`) để lưu/cập nhật dữ liệu mới và Nút Thêm (`btn_mission_add_goal`).

---

<a id="module-s09"></a>
# [S09] Phân hệ Trạng thái & Thành viên hoạt động (Member State & Info)

<a id="s09_member_info"></a>
## [s09_member_info] Màn hình Thông tin chi tiết thành viên

- **File nguồn:** `StateMemberInfoFragment.java`
- **Layout liên quan:** `s09_state_member_info_fragment.xml`
- **Chức năng chính:** Lấy và hiển thị thông tin thành viên bao gồm tên, trạng thái hoạt động, thời gian học hôm nay, hoạt động gần đây nhất (có tên rõ ràng) và thời gian học trung bình.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_state_title` ("Thông tin thành viên"), Phụ đề `tv_state_subtitle` ("Trạng thái hoạt động và tiến độ học tập").
  - **Thẻ Hồ sơ Thành viên (`cl_state_member_profile_card`):**
    - **`fl_state_avatar`:** Khung hiển thị Avatar thành viên.
    - **`tv_state_member_name`:** Lấy tên thành viên (ví dụ: "Tuấn Anh").
    - **`tv_state_member_status`:** Lấy trạng thái hoạt động hiện tại (ví dụ: "Đang học · trực tuyến" hoặc "Ngoại tuyến").
  - **Nút Chặn thành viên (`btn_state_block_member`):** Nút thao tác nhanh "Chặn thành viên này".
  - Các thẻ tiến độ học tập (Tiến độ học tập):
    - **a. Thời gian hôm nay (`cl_state_today_time_card`):** Lấy dữ liệu tổng thời gian học trong ngày (`tv_state_today_time_desc`, ví dụ: "55 phút · Trong app 35 phút").
    - **b. Hoạt động gần đây (`cl_state_recent_activity_card`):** Lấy dữ liệu hành động mới nhất (thoát phòng học, học flashcard, làm bài test) hiển thị rõ tên nội dung (`tv_state_recent_activity_desc`, ví dụ: "Luyện đề Mạng máy tính", "Học bộ thẻ Flashcard Từ vựng N2").
    - **c. Thời gian trung bình (`cl_state_week_history_card`):** Lấy dữ liệu thời gian học trung bình trong 7 ngày gần nhất (`tv_state_week_history_desc`, ví dụ: "Trung bình 1h 10p / ngày").

---

<a id="s09_state_member"></a>
## [s09_state_member] Màn hình Danh sách thành viên online

- **File nguồn:** `StateMembersFragment.java`
- **Layout liên quan:** `s09_state_members_fragment.xml`
- **Chức năng chính:** Lấy dữ liệu danh sách thành viên online/offline, tên, trạng thái hiện tại và số lượng nhóm học tập đang hoạt động.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_state_title` ("Thành viên online"), Phụ đề `tv_state_subtitle` ("Trạng thái hoạt động của các thành viên").
  - **Pill thống kê trực tuyến (`tv_state_online_count`):** Lấy dữ liệu tỉ lệ thành viên online và số nhóm hoạt động (ví dụ: "Trực tuyến 3 / 4").
  - **Danh sách các thẻ thành viên (`nsv_state_content`):** Cuộn danh sách các item thành viên `s09_state_member_state_item.xml`.
  - Chi tiết thông tin từng thẻ thành viên (`s09_state_member_state_item.xml`):
    - **`iv_state_user_icon`:** Icon đại diện/trạng thái.
    - **`tv_state_member_name`:** Lấy tên thành viên.
    - **`tv_state_member_description`:** Lấy trạng thái hiện tại và số lượng nhóm đang hoạt động (ví dụ: "Đang học nhóm NT118 · 2 nhóm hoạt động").
    - **`iv_state_chevron_right`:** Mũi tên bấm vào để xem thông tin chi tiết thành viên (`s09_state_member_info_fragment`).

---

<a id="module-s10"></a>
# [S10] Phân hệ Thống kê Thời gian & Xếp hạng Học tập (Study Statistics & Ranking)

<a id="s10_total_time"></a>
## [s10_total_time] Màn hình Thống kê Tổng thời gian học tập
- **File nguồn:** `StatisticsFragment.java`, `StatisticsViewModel.java`, `StatisticsRepository.java`
- **Layout liên quan:** `s10_statistics_total_time_fragment.xml`
- **Chức năng chính:** Lấy và hiển thị tổng thời gian học tập trong ngày, thời gian trung bình ngày trong tháng, và phân chia thời lượng theo từng hoạt động học tập.

### Chi tiết thành phần & Luồng xử lý:
  - **Header:** Nút quay lại (`btn_back`), Tiêu đề màn hình `tv_statistics_title` ("Thống kê học tập").
  - **Thanh tab điều hướng 3 chế độ (`ll_statistics_tabs`):**
    - **a. Tổng thời gian (`btn_statistics_tab_total_time`):** Tab đang chọn hiện tại.
    - **b. Phân bổ (`btn_statistics_tab_distribution`):** Chuyển sang màn hình phân bổ 24h (`s10_distribution`).
    - **c. Trung bình (`btn_statistics_tab_average`):** Chuyển sang màn hình thời gian trung bình (`s10_average`).
  - **Thẻ tổng thời gian học hôm nay (`ll_statistics_total_time_card`):** Lấy dữ liệu tổng thời gian tự học trong app và ngoài app hiển thị tại `tv_statistics_today_total_time` (ví dụ: "02 giờ 45 phút").
  - **Thẻ thời gian học trung bình ngày (`btn_statistics_average_day_card`):** Lấy dữ liệu trung bình ngày trong tháng hiển thị tại `tv_statistics_daily_average_time`.
  - **Danh sách thời gian theo từng tính năng:**
    - **a. Học Flashcard (`btn_statistics_feature_flashcard`):** Hiển thị thời gian học flashcard (`tv_statistics_flashcard_time`). Bấm vào sẽ mở màn hình chi tiết flashcard (`s10_flashcard`).
    - **b. Luyện đề Test (`btn_statistics_feature_test`):** Hiển thị thời gian luyện đề (`tv_statistics_test_time`). Bấm vào sẽ mở màn hình chi tiết test (`s10_test`).
    - **c. Học nhóm (`btn_statistics_feature_group`):** Hiển thị thời gian học nhóm (`tv_statistics_group_time`). Bấm vào sẽ mở bảng xếp hạng nhóm (`s10_ranking`).
    - **d. Tự học ngoài app (`ll_statistics_feature_outside`):** Hiển thị thời gian tự học ngoài app (`tv_statistics_outside_time`).

---

<a id="s10_distribution"></a>
## [s10_distribution] Màn hình Phân bổ thời gian học tập 24h
- **File nguồn:** `StatisticsFragment.java`
- **Layout liên quan:** `s10_statistics_distribution_fragment.xml`
- **Chức năng chính:** Lấy dữ liệu theo ngày được chọn (tháng/năm), hiển thị biểu đồ phân bổ thời gian học tập 24 giờ và chi tiết thời lượng từng danh mục.

### Chi tiết thành phần & Luồng xử lý:
  - **Header & Tabs:** Nút Back (`btn_back`), tiêu đề `tv_statistics_title`, và thanh tab điều hướng (`ll_statistics_tabs`).
  - **Thanh chọn ngày/tháng (`ll_statistics_date_nav`):** Nút tháng trước (`btn_statistics_prev_month`), nút chọn ngày (`btn_statistics_date_picker`), nút tháng sau (`btn_statistics_next_month`), và lưới ngày trong tuần (`rv_calendar_days`).
  - **Biểu đồ phân bổ 24h (`ll_statistics_chart_card`):**
    - Biểu đồ thanh ngang / cột phân bổ 24 giờ (`hbc_statistics_distribution_24h`).
    - Hiển thị tổng thời lượng trong ngày (`tv_statistics_chart_duration`).
  - **Thanh chú giải & thời lượng từng hoạt động:**
    - **a. Flashcard (`btn_statistics_legend_flashcard`):** Màu cam, hiển thị thời lượng (`tv_statistics_flashcard_duration`).
    - **b. Luyện đề Test (`btn_statistics_legend_test`):** Màu tím/xanh, hiển thị thời lượng (`tv_statistics_test_duration`).
    - **c. Học nhóm (`btn_statistics_legend_group`):** Màu xanh mint, hiển thị thời lượng (`tv_statistics_group_duration`).
    - **d. Tự học ngoài (`ll_statistics_legend_outside`):** Màu xám, hiển thị thời lượng (`tv_statistics_outside_duration`).

---

<a id="s10_average"></a>
## [s10_average] Màn hình Thời gian học trung bình
- **File nguồn:** `StatisticsFragment.java`
- **Layout liên quan:** `s10_statistics_average_fragment.xml`
- **Chức năng chính:** Lấy dữ liệu thống kê theo tháng/năm, tính toán và hiển thị thời gian học trung bình hàng ngày và hàng tuần kèm biểu đồ cột xu hướng.

### Chi tiết thành phần & Luồng xử lý:
  - **Header & Tabs:** Nút Back (`btn_back`), tiêu đề `tv_statistics_title`, và thanh tab điều hướng (`ll_statistics_tabs`).
  - **Thanh điều hướng ngày/tháng (`ll_statistics_date_nav`):** Lưới lịch chọn ngày (`rv_calendar_days`) và bộ chọn tháng.
  - **Thẻ tổng kết trung bình (`ll_statistics_summary`):**
    - **a. Trung bình ngày (`tv_statistics_daily_average`):** Lấy dữ liệu thời gian học trung bình mỗi ngày trong chu kỳ đã chọn (ví dụ: "1 giờ 15 phút / ngày").
    - **b. Trung bình tuần (`tv_statistics_weekly_average`):** Lấy dữ liệu thời gian học trung bình theo tuần (ví dụ: "8 giờ 45 phút / tuần").
  - **Biểu đồ cột xu hướng các ngày gần đây (`bc_statistics_recent_days`):** Trực quan hóa thời lượng học qua từng ngày để so sánh mức độ chuyên cần.

---

<a id="s10_flashcard"></a>
## [s10_flashcard] Màn hình Thống kê Flashcard
- **File nguồn:** `StatisticsFragment.java`
- **Layout liên quan:** `s10_statistics_flashcard_fragment.xml`, `s10_statistics_flashcard_item.xml`
- **Chức năng chính:** Lấy dữ liệu học flashcard theo tháng/năm, hiển thị biểu đồ tròn tiến độ và danh sách chi tiết các bộ thẻ đã ôn luyện.

### Chi tiết thành phần & Luồng xử lý:
  - **Header:** Nút Back (`btn_back`), tiêu đề `tv_statistics_title` ("Thống kê Flashcard"), phụ đề `tv_statistics_subtitle`.
  - **Thanh điều hướng thời gian (`ll_statistics_date_nav`):** Nút chuyển tháng và lưới chọn ngày (`rv_calendar_days`).
  - **Biểu đồ Donut Chart Flashcard (`pc_statistics_flashcard`):** Hiển thị trực quan tỷ lệ % tiến độ ghi nhớ và hoàn thành các bộ thẻ.
  - **Danh sách chi tiết bộ thẻ (`ll_statistics_flashcard_list`):** Nạp danh sách thẻ sử dụng layout `s10_statistics_flashcard_item.xml`:
    - Thanh vạch màu chỉ thị (`v_statistics_flashcard_indicator`).
    - Tên bộ thẻ Flashcard (`tv_statistics_flashcard_title`).
    - Tiến độ & số lượt ôn tập (`tv_statistics_flashcard_progress` - ví dụ: "Đã ôn 3 lượt · 85%").
    - Thời gian đã học (`tv_statistics_flashcard_duration` - ví dụ: "25 phút").

---

<a id="s10_test"></a>
## [s10_test] Màn hình Thống kê Kết quả Luyện đề
- **File nguồn:** `StatisticsFragment.java`
- **Layout liên quan:** `s10_statistics_test_fragment.xml`, `s10_statistics_test_item.xml`
- **Chức năng chính:** Lấy dữ liệu làm bài test theo tháng/năm, tính toán tỷ lệ đúng/sai trên biểu đồ tròn Donut và danh sách lịch sử thi.

### Chi tiết thành phần & Luồng xử lý:
  - **Header:** Nút Back (`btn_back`), tiêu đề `tv_statistics_title` ("Thống kê Luyện đề"), phụ đề `tv_statistics_subtitle`.
  - **Thanh điều hướng thời gian (`ll_statistics_date_nav`):** Nút chuyển tháng và lưới ngày (`rv_calendar_days`).
  - **Biểu đồ Donut Chart kết quả bài thi (`pc_statistics_test`):** Tính toán và biểu diễn phần trăm số câu đúng / số câu sai trên toàn bộ các bài thi.
  - **Danh sách chi tiết các bài kiểm tra (`ll_statistics_test_list`):** Nạp danh sách các bài test sử dụng layout `s10_statistics_test_item.xml`:
    - Vạch màu trạng thái kết quả (`v_statistics_test_indicator`).
    - Tên bài kiểm tra (`tv_statistics_test_title` - ví dụ: "Cơ sở dữ liệu SQL").
    - Kết quả làm bài (`tv_statistics_test_result` - ví dụ: "42/50 câu đúng · 84%").
    - Thời gian làm bài (`tv_statistics_test_duration` - ví dụ: "31 phút 26 giây").

---

<a id="s10_ranking"></a>
## [s10_ranking] Màn hình Bảng xếp hạng Nhóm học tập
- **File nguồn:** `StatisticsFragment.java`
- **Layout liên quan:** `s10_statistics_ranking_fragment.xml`, `s10_statistics_ranking_item.xml`
- **Chức năng chính:** Lấy dữ liệu tuần và nhóm học được chọn, hiển thị thời gian học trung bình toàn nhóm và bảng xếp hạng thành viên thi đua.

### Chi tiết thành phần & Luồng xử lý:
  - **Header:** Nút Back (`btn_back`), tiêu đề `tv_statistics_title` ("Bảng xếp hạng"), phụ đề `tv_statistics_subtitle`.
  - **Bộ lọc tuần & nhóm học:**
    - Thanh chuyển tuần (`ll_statistics_week_nav`): Nút tuần trước (`btn_statistics_prev_week`), nút chọn tuần (`btn_statistics_week_picker`), nút tuần sau (`btn_statistics_next_week`).
    - Thanh cuộn chọn nhóm học (`hsv_statistics_group_tabs`): Danh sách các nhóm học của người dùng (ví dụ: `btn_statistics_group_tab_1` - "NT118 · Đồ án nhóm 15").
  - **Thẻ thời gian học trung bình của nhóm (`ll_statistics_average_card`):** Lấy dữ liệu thời gian học trung bình mà tất cả thành viên đã dành cho nhóm (`tv_statistics_group_average_time` - ví dụ: "Trung bình nhóm: 4h 20p").
  - **Danh sách bảng xếp hạng thành viên (`ll_statistics_ranking_list`):** Nạp danh sách xếp hạng thành viên sử dụng layout `s10_statistics_ranking_item.xml`:
    - Thứ hạng (`tv_statistics_ranking_position` - ví dụ: "#1", "#2", "#3").
    - Avatar thành viên (`fl_statistics_ranking_avatar`, `tv_statistics_ranking_avatar_text`).
    - Tên thành viên (`tv_statistics_ranking_user_name`).
    - Thời gian học tích lũy trong tuần (`tv_statistics_ranking_study_time` - ví dụ: "12 giờ 30 phút").
    - **Tương tác:** Nhấn vào item thành viên bất kỳ sẽ điều hướng sang màn hình Thông tin chi tiết thành viên (`s09_member_info`).

---

<a id="module-s11"></a>
# [S11] Phân hệ Kênh trò chuyện & Tin nhắn (Group Chat & Messages)

<a id="s11_message_chat"></a>
## [s11_message_chat] Màn hình Kênh chat cuộc trò chuyện

- **File nguồn:** `MessageChatFragment.java`
- **Layout liên quan:** `s11_message_chat_fragment.xml`
- **Chức năng chính:** Lấy và hiển thị luồng tin nhắn chat bao gồm tên người gửi, thời gian, nội dung tin nhắn, tổng số thành viên nhóm và số thành viên đang trực tuyến.

### Chi tiết thành phần & Luồng xử lý:

  - **Top App Bar:**
    - Nút Back (`btn_back`).
    - **Tiêu đề `tv_message_chat_title`:** Tên kênh chat / tên nhóm.
    - **Phụ đề `tv_message_chat_subtitle`:** Lấy tổng số thành viên và số lượng thành viên đang active/online (ví dụ: "5 thành viên · 3 trực tuyến").
    - Nút tùy chọn thêm `iv_message_chat_settings` (icon 3 chấm).
  - Khung chứa danh sách tin nhắn (`scroll_messages` & `ll_messages_container`): Cuộn hiển thị các bong bóng tin nhắn chat `s11_message_chat_item.xml`.
  - **Cấu trúc tin nhắn (`s11_message_chat_item.xml`):**
    - **`tv_message_sender_info`:** Lấy tên người gửi và mốc thời gian (ví dụ: "Bạn · 09:19" hoặc "Dương · 09:20").
    - **`tv_message_content`:** Lấy văn bản nội dung tin nhắn gửi đi.
  - **Thanh nhập tin nhắn ở đáy (`bottom_input_bar`):**
    - Nút đính kèm `iv_message_attach` (icon dấu "+") để chọn và đính kèm tệp/hình ảnh.
    - Ô nhập tin nhắn `et_message_input` (hint: "Nhập tin nhắn...").
    - Nút gửi `iv_message_send` để đăng tin nhắn mới lên kênh chat.

---

<a id="s11_message_reply"></a>
## [s11_message_reply] Màn hình Trả lời & Thao tác tin nhắn

- **File nguồn:** `MessageReplyFragment.java`
- **Layout liên quan:** `s11_message_reply_fragment.xml`
- **Chức năng chính:** Quản lý thao tác với tin nhắn đã chọn: gửi URL tệp đính kèm mới, chỉnh sửa nội dung, trả lời tin nhắn hoặc thu hồi/xóa tin nhắn trong trường hợp cần thiết.

### Chi tiết thành phần & Luồng xử lý:

  - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_message_reply_title` ("Chi tiết tin nhắn"), Phụ đề `tv_message_reply_subtitle` ("Tùy chọn phản hồi hoặc thao tác với tin nhắn").
  - **Thẻ tin nhắn được trích dẫn (`ll_message_quoted_card`):**
    - **`tv_message_quoted_sender_time`:** Lấy tên người gửi và thời gian của tin nhắn gốc (ví dụ: "Dương · 09:24").
    - **`tv_message_quoted_content`:** Lấy nội dung văn bản của tin nhắn gốc.
    - **`tv_message_quoted_attachment`:** Hiển thị đường dẫn URL/tên tệp đính kèm đi kèm tin nhắn (ví dụ: "▤ Report_NT118.pdf").
  - Danh sách menu thao tác (Thao tác với tin nhắn):
    - **a. Trả lời tin nhắn (`cl_message_action_reply`):** Chọn trích dẫn tin nhắn và gõ phản hồi trực tiếp.
    - **b. Đính kèm tài liệu (`cl_message_action_attach`):** Gửi đường dẫn URL tệp mới đính kèm cùng tin nhắn phản hồi.
    - **c. Sửa / thu hồi tin nhắn (`cl_message_action_edit`):** Cho phép chỉnh sửa nội dung tin nhắn, thay thế URL tệp đính kèm mới hoặc thu hồi/xóa tin nhắn khỏi cuộc trò chuyện.
  - **Nút Xác nhận (`btn_message_confirm_action`):** Nút "Xác nhận" ở đáy màn hình để thực thi hành động đã chọn (gửi phản hồi, gửi URL tệp mới, sửa văn bản hoặc xóa tin nhắn).

---

<a id="module-s12"></a>
# [S12] Phân hệ Cuộc gọi trực tuyến & Thiết bị (Meeting Room & Devices)

<a id="s12_meeting"></a>
## [s12_meeting] Màn hình Cuộc gọi & Cấu hình thiết bị

- **File nguồn:** `MeetingRoomFragment.java`, `MeetingDevicesFragment.java`
- **Chức năng chính:** Lấy dữ liệu avatar, tên thành viên, tên nhóm, loại nhóm (cố định hay gọi nhanh), trạng thái mic, camera, loa ngoài, kết nối Wi-Fi/4G và tổng số người hiện có trong cuộc gọi.

### Chi tiết thành phần & Luồng xử lý:

  - **Màn hình Phòng học/Cuộc gọi (`s12_meeting_room_fragment.xml`):**
    - **Header:** Nút Back (`btn_back`), Tiêu đề nhóm `tv_meeting_room_title` (ví dụ: "NT118 · Đồ án nhóm 15"), Phụ đề `tv_meeting_room_subtitle` (hiển thị loại nhóm "Phòng cố định / Phòng nhanh" và trạng thái "Bạn đang tham gia"), Nút Cài đặt `iv_meeting_settings`.
    - **Sân khấu (bố cục do `MeetingStagePlanner` quyết định, ô dùng `s12_meeting_tile.xml`):**
      - **Lưới (`gl_meeting_grid`):** chưa ai ghim/trình chiếu và không phải cuộc gọi 1-1; tối đa 6 ô, dư thì ô cuối là "N người khác". Người đang nói có viền sáng; không bật camera thì hiện avatar chữ cái đầu. Chạm một ô để ghim.
      - **Tập trung (`fl_meeting_main` + dải `ll_meeting_strip`):** người được ghim ở ô lớn, những người còn lại ở dải ô nhỏ. Nút "Bỏ ghim" ở thanh dưới trả về bố cục cũ.
      - **Trình chiếu:** có người khác chia sẻ màn hình thì màn hình đó phủ toàn màn hình; chạm vào màn hình chia sẻ để ẩn/hiện toàn bộ phần tử nổi (thanh trên, dải ô nhỏ, thanh điều khiển); nút "Thoát xem" (`btn_meeting_exit_view`) thôi xem, quay về bố cục thường cho tới khi người đó chia sẻ lại.
      - **Cuộc gọi 1-1:** người kia phủ toàn màn hình, ô tự xem nhỏ (`fl_meeting_pip`) kéo thả được; chạm ô lớn để ẩn/hiện phần tử nổi.
    - **Thanh điều khiển dạng pill (`ll_bottom_controls`):** Thoát xem/Bỏ ghim (`btn_meeting_exit_view`, chỉ ở bố cục tập trung/trình chiếu), Mic (`btn_meeting_mic`), Camera (`btn_meeting_camera`), Chia sẻ màn hình (`btn_meeting_share`), Chat (`btn_meeting_chat`) và Rời phòng (`btn_meeting_leave`).
  - **Màn hình Cấu hình thiết bị cuộc gọi (`s12_meeting_devices_fragment.xml`):**
    - **Lấy trạng thái phần cứng & kết nối (`tv_meeting_devices_section_title`):**
    - **a. `ll_meeting_mic_card`:** Lấy trạng thái Mic (`tv_meeting_mic_status`, ví dụ: "Đang bật · Có thể đổi thiết bị").
    - **b. `ll_meeting_camera_card`:** Lấy trạng thái Camera (`tv_meeting_camera_status`, ví dụ: "Đang bật · Trước / Sau").
    - **c. `ll_meeting_speaker_card`:** Lấy trạng thái Loa ngoài (`tv_meeting_speaker_status`, ví dụ: "Đang bật").
    - **d. `ll_meeting_network_card`:** Lấy trạng thái chất lượng mạng Wi-Fi / 4G (`tv_meeting_network_status`, ví dụ: "Ổn định · 4G / Wi-Fi").
    - Hiển thị tổng số người trong cuộc gọi (`tv_meeting_participants_status`): Lấy số lượng người tham gia thực tế (ví dụ: "4 người trong cuộc gọi").
    - **Nút Lưu & Quay lại (`btn_meeting_save_return`):** Lưu cấu hình thiết bị và quay lại màn hình phòng gọi.

---

<a id="module-s13"></a>
# [S13] Phân hệ Cài đặt Thông báo & Chế độ học (Notifications Center & Settings)

<a id="s13_notifications"></a>
## [s13_notifications] Trung tâm & Chỉnh sửa Cài đặt Thông báo

- **File nguồn:** `NotificationsCenterFragment.java`, `NotificationsSettingsFragment.java`
- **Chức năng chính:** Hiển thị danh sách thông báo và cho phép người dùng chỉnh sửa các tùy chọn bật/tắt/nhắc nhở thông báo.

### Chi tiết thành phần & Luồng xử lý:

  - **Giao diện Trung tâm thông báo (`s13_notifications_center_fragment.xml`):**
    - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_notifications_title` ("Trung tâm thông báo"), Phụ đề `tv_notifications_subtitle` ("Xem và quản lý tất cả thông báo").
    - **Thanh lọc Tab (`ll_notifications_tabs_container`):** Lọc theo tab "Tất cả" (`tv_notifications_tab_all`) hoặc "Chưa đọc" (`tv_notifications_tab_unread`).
    - **Danh sách thông báo (`ll_notifications_list`):** Cuộn danh sách các thẻ thông báo `s13_notifications_item.xml`.
  - Giao diện Chỉnh sửa cài đặt thông báo (`s13_notifications_settings_fragment.xml`):
    - **Header:** Nút Back (`btn_back`), Tiêu đề `tv_notifications_settings_title` ("Cài đặt thông báo").
    - Danh sách thẻ chỉnh sửa thông báo (Tùy chỉnh thông báo):
    - **a. Tin nhắn nhóm (`btn_notifications_group_messages`):** Chỉnh sửa trạng thái nhận thông báo tin nhắn nhóm (`tv_notifications_group_messages_status`: Bật / Tắt / Chỉ khi nhắc tên).
    - **b. Cuộc gọi & mời họp (`btn_notifications_calls`):** Chỉnh sửa trạng thái nhận cuộc gọi/lời mời vào phòng học (`tv_notifications_calls_status`: Bật / Tắt).
    - **c. Nhắc lịch học (`btn_notifications_schedule`):** Chỉnh sửa lịch nhắc hẹn học tập (`tv_notifications_schedule_status`: Bật / Tắt / Nhắc trước 15 phút).
    - **d. Nhắc flashcard học dở (`btn_notifications_flashcard`):** Chỉnh sửa tần suất nhắc nhở ôn tập bộ thẻ chưa xong (`tv_notifications_flashcard_status`: Bật / Tắt / Hàng ngày).
    - **Banner Chế độ Không làm phiền (`ll_notifications_dnd_banner`):** Hiển thị trạng thái chế độ tự động bật "Không làm phiền khi tự học" để tránh xao nhãng.

---
