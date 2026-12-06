"""Cau hinh noi man hinh: sinh Fragment class + nav graph + registry.

Chay lai duoc nhieu lan (idempotent): noi dung file sinh ra duoc ghi de hoan
toan, cac man hinh do nguoi viet tay (auth/home/study/statistics) khong bi dong
toi.

Cach dung:
    python gen_screens.py            # chi bao cao
    python gen_screens.py --write    # ghi file
"""

import glob
import io
import json
import os
import re
import sys

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

MAIN = r"D:\temp\fe-connect\app\StudyY\app\src\main"
LAYOUT = os.path.join(MAIN, "res", "layout")
JAVA = os.path.join(MAIN, "java", "com", "doan", "studyy")
NAV = os.path.join(MAIN, "res", "navigation")
ASSET = os.path.join(MAIN, "assets", "screen_registry.json")

WRITE = "--write" in sys.argv

# module -> (package, nav graph id, nav graph file)
MODULES = {
    3: ("flashcard", "flashcard_nav", "flashcard_nav.xml"),
    4: ("test", "test_nav", "test_nav.xml"),
    5: ("group", "group_nav", "group_nav.xml"),
    6: ("calendar", "calendar_nav", "calendar_nav.xml"),
    7: ("mission", "mission_nav", "mission_nav.xml"),
    9: ("group", "state_nav", "state_nav.xml"),
    11: ("message", "message_nav", "message_nav.xml"),
    12: ("room", "meeting_nav", "meeting_nav.xml"),
    13: ("notifications", "notifications_nav", "notifications_nav.xml"),
}

# ---------------------------------------------------------------------------
# Man hinh: (spec_id, layout, module, ten hien thi)
#
# Chi liet ke man hinh THAT SU dieu huong duoc (page). Cac layout item/dialog
# khong nam trong danh sach nay.
# ---------------------------------------------------------------------------
SCREENS = [
    # ---- 3. Flashcard -----------------------------------------------------
    ("cl_flashcard_lib_root", "s03_flashcard_base_fragment", 3, "Thư viện thẻ"),
    ("cl_flashcard_set_root", "s03_flashcard_set_fragment", 3, "Chi tiết bộ thẻ"),
    ("cl_flashcard_create_root", "s03_flashcard_create_fragment", 3, "Tạo bộ thẻ"),
    ("cl_flashcard_import_root", "s03_flashcard_import_fragment", 3, "Nhập thẻ"),
    ("cl_flashcard_front_root", "s03_flashcard_front_fragment", 3, "Mặt trước thẻ"),
    ("cl_flashcard_back_root", "s03_flashcard_back_fragment", 3, "Mặt sau thẻ"),
    ("cl_flashcard_results_root", "s03_flashcard_results_fragment", 3, "Kết quả flashcard"),

    # ---- 4. Luyện đề ------------------------------------------------------
    ("cl_test_explore_root", "s04_test_explore_fragment", 4, "Khám phá đề"),
    ("cl_test_my_tests_root", "s04_test_my_tests_fragment", 4, "Đề của tôi"),
    ("cl_test_completed_root", "s04_test_completed_fragment", 4, "Đã hoàn thành"),
    ("cl_test_details_root", "s04_test_details_fragment", 4, "Chi tiết đề"),
    ("cl_test_taking_root", "s04_test_taking_fragment", 4, "Đang làm bài"),
    ("cl_test_results_root", "s04_test_results_fragment", 4, "Kết quả"),
    ("cl_test_review_wrong_root", "s04_test_review_wrong_fragment", 4, "Xem câu sai"),
    ("cl_test_settings_root", "s04_test_settings_fragment", 4, "Cài đặt đề"),
    ("cl_test_edit_settings_root", "s04_test_edit_settings_fragment", 4, "Sửa cài đặt"),
    ("cl_test_enter_manual_root", "s04_test_enter_manual_fragment", 4, "Nhập câu hỏi"),
    ("cl_test_enter_questions_root", "s04_test_enter_questions_fragment", 4, "Danh sách câu hỏi"),
    ("cl_test_question_list_root", "s04_test_question_list_fragment", 4, "Sơ đồ câu hỏi"),

    # ---- 5. Nhóm ----------------------------------------------------------
    ("cl_group_rooms_root", "s05_group_rooms_fragment", 5, "Danh sách nhóm"),
    ("cl_group_create_root", "s05_group_create_fragment", 5, "Tạo nhóm"),
    ("cl_group_details_root", "s05_group_details_fragment", 5, "Chi tiết nhóm"),
    ("cl_group_members_root", "s05_group_members_fragment", 5, "Thành viên nhóm"),
    ("cl_group_blocks_root", "s05_group_blocks_fragment", 5, "Danh sách chặn"),
    ("cl_group_join_pass_root", "s05_group_join_pass_fragment", 5, "Nhập mật khẩu nhóm"),

    # ---- 6. Lịch ----------------------------------------------------------
    ("cl_calendar_events_root", "s06_calendar_events_fragment", 6, "Lịch"),
    ("cl_calendar_create_event_root", "s06_calendar_create_event_fragment", 6, "Tạo sự kiện"),
    ("cl_calendar_adjust_root", "s06_calendar_adjust_fragment", 6, "Sửa sự kiện"),
    ("cl_calendar_adjust_time_root", "s06_calendar_adjust_time_fragment", 6, "Chọn giờ"),
    ("cl_calendar_recurrence_root", "s06_calendar_recurrence_fragment", 6, "Lặp lại"),

    # ---- 7. Mục tiêu ------------------------------------------------------

    # ---- 9. Trạng thái thành viên ----------------------------------------
    ("cl_state_members_root", "s09_state_members_fragment", 9, "Thành viên online"),
    ("cl_state_member_info_root", "s09_state_member_info_fragment", 9, "Thông tin thành viên"),

    # ---- 11. Tin nhắn -----------------------------------------------------
    ("cl_message_chat_root", "s11_message_chat_fragment", 11, "Trò chuyện"),

    # ---- 12. Cuộc gọi -----------------------------------------------------
    ("cl_meeting_room_root", "s12_meeting_room_fragment", 12, "Phòng gọi"),
    ("cl_meeting_devices_root", "s12_meeting_devices_fragment", 12, "Thiết bị"),

    # ---- 13. Thông báo ----------------------------------------------------
    ("cl_notifications_center_root", "s13_notifications_center_fragment", 13, "Trung tâm thông báo"),
    ("cl_notifications_settings_root", "s13_notifications_settings_fragment", 13, "Cài đặt thông báo"),
]

# ---------------------------------------------------------------------------
# Route: view id -> spec id dich. Chi khai bao nut co y nghia dieu huong that.
# Nut chua co man hinh dich se do BaseScreenFragment bo qua (khong gan listener).
# ---------------------------------------------------------------------------
ROUTES = {
    "cl_flashcard_lib_root": [
        ("btn_flashcard_create_set", "cl_flashcard_create_root"),
        ("btn_flashcard_avatar", "sv_auth_profile_root"),
        ("cl_flashcard_set_root", "cl_flashcard_front_root"),
    ],
    "cl_flashcard_create_root": [
        ("btn_flashcard_back", "cl_flashcard_lib_root"),
        ("btn_flashcard_back_overlay", "cl_flashcard_lib_root"),
        ("btn_flashcard_import", "cl_flashcard_import_root"),
        ("btn_flashcard_save", "cl_flashcard_lib_root"),
    ],
    "cl_flashcard_import_root": [
        ("btn_flashcard_back", "cl_flashcard_create_root"),
    ],
    "cl_flashcard_front_root": [
        ("btn_flashcard_back", "cl_flashcard_lib_root"),
        ("btn_flashcard_flip", "cl_flashcard_back_root"),
        ("btn_flashcard_next", "cl_flashcard_back_root"),
        ("btn_flashcard_previous_card", "cl_flashcard_back_root"),
    ],
    "cl_flashcard_back_root": [
        ("btn_flashcard_back", "cl_flashcard_lib_root"),
        ("btn_flashcard_rate_good", "cl_flashcard_front_root"),
        ("btn_flashcard_rate_again", "cl_flashcard_front_root"),
        ("btn_flashcard_previous_card", "cl_flashcard_front_root"),
    ],

    "cl_group_rooms_root": [
        ("btn_group_create_room", "cl_group_create_root"),
        ("btn_group_avatar", "sv_auth_profile_root"),
        ("cl_group_set_root", "cl_group_details_root"),
    ],
    "cl_group_create_root": [
        ("btn_group_back", "cl_group_rooms_root"),
        ("btn_group_create", "cl_group_details_root"),
    ],
    "cl_group_details_root": [
        ("btn_group_back", "cl_group_rooms_root"),
        ("btn_group_members", "cl_group_members_root"),
        ("btn_group_members_route", "cl_group_members_root"),
        ("btn_group_chat", "cl_message_chat_root"),
        ("btn_group_blocked_list", "cl_group_blocks_root"),
        ("btn_group_leave", "cl_group_rooms_root"),
        ("btn_group_join", "cl_group_rooms_root"),
    ],
    "cl_group_members_root": [
        ("btn_group_back", "cl_group_details_root"),
        ("cl_group_member_box_root", "cl_state_member_info_root"),
    ],
    "cl_group_blocks_root": [
        ("btn_group_back", "cl_group_details_root"),
    ],
    "cl_group_join_pass_root": [
        ("btn_group_back", "cl_group_rooms_root"),
        ("btn_group_join_confirm", "cl_group_details_root"),
    ],

    "cl_state_members_root": [
        ("btn_state_back", "cl_group_details_root"),
        ("btn_state_member_1", "cl_state_member_info_root"),
        ("btn_state_member_2", "cl_state_member_info_root"),
        ("btn_state_member_3", "cl_state_member_info_root"),
        ("btn_state_member_4", "cl_state_member_info_root"),
    ],
    "cl_state_member_info_root": [
        ("btn_state_back", "cl_state_members_root"),
    ],

    "cl_calendar_events_root": [
        ("btn_calendar_back", "cl_home_root"),
        ("btn_calendar_create_event", "cl_calendar_create_event_root"),
    ],
    "cl_calendar_create_event_root": [
        ("btn_calendar_back", "cl_calendar_events_root"),
        ("btn_calendar_save", "cl_calendar_events_root"),
        ("btn_calendar_recurrence", "cl_calendar_recurrence_root"),
        ("btn_calendar_start_time", "cl_calendar_adjust_time_root"),
        ("btn_calendar_end_time", "cl_calendar_adjust_time_root"),
    ],
    "cl_calendar_adjust_root": [
        ("btn_calendar_back", "cl_calendar_create_event_root"),
        ("btn_calendar_save", "cl_calendar_create_event_root"),
        ("btn_calendar_delete", "cl_calendar_events_root"),
        ("btn_calendar_recurrence", "cl_calendar_recurrence_root"),
    ],
    "cl_calendar_adjust_time_root": [
        ("btn_calendar_save", "cl_calendar_create_event_root"),
    ],
    "cl_calendar_recurrence_root": [
        ("btn_calendar_back", "cl_calendar_create_event_root"),
        ("btn_calendar_save_recurrence", "cl_calendar_create_event_root"),
    ],

    "cl_notifications_settings_root": [
        ("btn_back", "cl_notifications_center_root"),
    ],
}

# Man hinh co them route tu Home (khong nam trong file nay vi home da duoc
# viet tay). Ghi de o day de ro rang:
EXTRA_ROUTES_ON_EXISTING = {
    "cl_home_root": [
        ("btn_home_avatar", "sv_auth_profile_root"),
        ("btn_home_schedule", "cl_calendar_events_root"),
        ("btn_home_statistics", "cl_statistics_total_time_root"),
        ("btn_home_view_all", "cl_home_view_all_root"),
        ("btn_home_today_study", "cl_studyout_timing_root"),
    ],
    "cl_home_view_all_root": [
        ("btn_back", "cl_home_root"),
        ("btn_home_study_outside", "cl_studyout_timing_root"),
        ("btn_home_schedule", "cl_calendar_events_root"),
        ("btn_home_statistics", "cl_statistics_total_time_root"),
        ("btn_home_notifications", "cl_notifications_center_root"),
        ("btn_home_group_activity", "cl_group_rooms_root"),
    ],
    "cl_statistics_total_time_root": [
        ("btn_back", "cl_home_root"),
    ],
    "cl_statistics_distribution_root": [
        ("btn_back", "cl_home_root"),
    ],
    "cl_statistics_average_root": [
        ("btn_back", "cl_home_root"),
    ],
    "cl_statistics_flashcard_root": [
        ("btn_back", "cl_statistics_total_time_root"),
    ],
    "cl_statistics_test_root": [
        ("btn_back", "cl_statistics_total_time_root"),
    ],
    "cl_statistics_ranking_root": [
        ("btn_back", "cl_statistics_total_time_root"),
    ],
}

# Man hinh da co Fragment viet tay -> khong sinh class moi
EXISTING_CLASS = {
    "cl_home_root": "com.doan.studyy.features.home.ui.HomeFragment",
    "cl_home_view_all_root": "com.doan.studyy.features.home.ui.AllFragment",
    "cl_statistics_total_time_root": "com.doan.studyy.features.statistics.ui.TotalTimeFragment",
    "cl_statistics_distribution_root": "com.doan.studyy.features.statistics.ui.DistributionFragment",
    "cl_statistics_average_root": "com.doan.studyy.features.statistics.ui.AverageFragment",
    "cl_statistics_flashcard_root": "com.doan.studyy.features.statistics.ui.FlashcardFragment",
    "cl_statistics_test_root": "com.doan.studyy.features.statistics.ui.TestFragment",
    "cl_statistics_ranking_root": "com.doan.studyy.features.statistics.ui.RankingFragment",
}


def class_name(layout):
    """s03_flashcard_lib_fragment -> FlashcardLibFragment."""
    base = re.sub(r"^s\d+_", "", layout)
    base = re.sub(r"_(fragment|sheet)$", "", base)
    return "".join(p[:1].upper() + p[1:] for p in base.split("_")) + "Fragment"


def module_of(layout, spec_id):
    return None


# spec id -> (module, package, graph)
def resolve(spec_id):
    for sid, lay, mod, _ in SCREENS:
        if sid == spec_id:
            pkg, graph, gfile = MODULES[mod]
            return lay, mod, pkg, graph, gfile
    return None


def main():
    print(f"{'SPEC':38s} {'CLASS':30s} MODULE")
    print("-" * 88)

    generated = []
    for sid, lay, mod, label in SCREENS:
        if sid in EXISTING_CLASS:
            print(f"{sid:38s} {'(viet tay)':30s} {mod}")
            continue
        pkg, graph, gfile = MODULES[mod]
        cls = class_name(lay)
        fqcn = f"com.doan.studyy.features.{pkg}.ui.{cls}"
        print(f"{sid:38s} {cls:30s} {mod}")
        generated.append({
            "spec": sid, "layout": lay, "module": mod, "label": label,
            "pkg": pkg, "cls": cls, "fqcn": fqcn, "graph": graph, "gfile": gfile,
        })

    print(f"\n{len(generated)} fragment se sinh, "
          f"{len(SCREENS) - len(generated)} da co san")

    # ---- kiem tra moi layout ton tai
    print("\n=== kiem tra layout")
    missing = []
    for sid, lay, mod, label in SCREENS:
        if not os.path.isfile(os.path.join(LAYOUT, lay + ".xml")):
            missing.append(lay)
    print("  thieu:", missing if missing else "khong")

    # ---- kiem tra id goc cua layout co trung voi spec id
    print("=== kiem tra id goc")
    bad = []
    for sid, lay, mod, label in SCREENS:
        p = os.path.join(LAYOUT, lay + ".xml")
        if not os.path.isfile(p):
            continue
        s = io.open(p, encoding="utf-8", errors="replace").read()
        s = re.sub(r"<!--.*?-->", "", s, flags=re.S)
        m = re.search(r'android:id="@\+id/([A-Za-z0-9_]+)"', s)
        root = m.group(1) if m else None
        if root != sid:
            bad.append((lay, root, sid))
    if bad:
        print("  CAN SUA id goc:")
        for lay, root, sid in bad:
            print(f"    {lay:44s} hien {root!s:34s} -> can {sid}")
    else:
        print("  tat ca dung")

    if not WRITE:
        print("\n(chay lai voi --write de ghi file)")
        return

    write_all(generated)


def write_all(generated):
    print("\n=== ghi fragment")
    for g in generated:
        d = os.path.join(JAVA, "features", g["pkg"], "ui")
        os.makedirs(d, exist_ok=True)
        path = os.path.join(d, g["cls"] + ".java")
        src = f'''package com.doan.studyy.features.{g["pkg"]}.ui;

import com.doan.studyy.core.base.BaseScreenFragment;

/**
 * Màn hình "{g["label"]}" (module {g["module"]}).
 *
 * <p>Chỉ hiển thị layout và nối route khai báo trong
 * {{@code assets/screen_registry.json}} — chưa có API backend nên dữ liệu là
 * mẫu tĩnh. Khi module được làm thật, thay phần thân bằng ViewModel và gọi
 * repository tương ứng.
 */
public final class {g["cls"]} extends BaseScreenFragment {{

    public {g["cls"]}() {{
    }}
}}
'''
        io.open(path, "w", encoding="utf-8", newline="\n").write(src)
    print(f"  {len(generated)} file")

    # ---- nav graph
    print("=== ghi nav graph")
    by_graph = {}
    for g in generated:
        by_graph.setdefault(g["graph"], (g["gfile"], []))[1].append(g)

    # them man hinh viet tay vao graph cua no
    MANUAL = {
        "cl_home_root": ("home_nav", "home_nav.xml", 2, "Trang chủ"),
        "cl_home_view_all_root": ("home_nav", "home_nav.xml", 2, "Tất cả tính năng"),
    }

    for graph, (gfile, items) in by_graph.items():
        write_graph(graph, gfile, items)

    print("  xong")


def write_graph(graph, gfile, items):
    """Sinh nav graph. Man hinh dau tien la start destination."""
    frags = []
    for g in items:
        frags.append(f'''    <fragment
        android:id="@+id/{g["spec"]}"
        android:name="{g["fqcn"]}" />
''')

    body = "\n".join(frags)
    xml = f'''<?xml version="1.0" encoding="utf-8"?>
<!--
  Sinh tu tools gen_screens.py — dung sua tay, chay lai script sau khi doi
  danh sach man hinh trong SCREENS.

  Moi man hinh la mot fragment rong ke thua BaseScreenFragment: layout lay tu
  assets/screen_registry.json, route cung lay tu do. Module chua co API backend
  nen du lieu hien thi la mau tinh.
-->
<navigation xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/{graph}"
    app:startDestination="@id/{items[0]["spec"]}">

{body}
</navigation>
'''
    p = os.path.join(NAV, gfile)
    io.open(p, "w", encoding="utf-8", newline="\n").write(xml)
    print(f"  {gfile:24s} {len(items)} fragment")


if __name__ == "__main__":
    main()