"""Noi route cho cac man hinh "mo coi" (khong nut nao tro toi).

Van de: 25 man hinh co trong registry + nav graph + layout nhung khong co
duong vao. Nguoi dung khong bao gio nhin thay chung -> coi nhu khong ton tai.

Nguyen tac chon route:
  - Chi noi nut CO THAT trong layout (id doc tu file xml, khong bia).
  - Back / dong  -> man hinh cha hop ly (khong phai man hinh truoc tuy tien).
  - Chi dung `navigate`; BaseScreenFragment tu gan listener theo registry.
  - Khong noi nut da co route roi.

Cach dung:
    python gen_orphan_routes.py           # bao cao
    python gen_orphan_routes.py --write   # ghi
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
REGISTRY = os.path.join(MAIN, "assets", "screen_registry.json")

WRITE = "--write" in sys.argv

# spec nguon -> [(view id, target spec id)]
NEW_ROUTES = {
    # ---- 4. Luyện đề: luồng chính  --------------------------------
    # Tab "Bài của tôi" / "Đã làm" ở màn Khám phá
    "cl_test_explore_root": [
        ("node_422_1029", "cl_test_my_tests_root"),
        ("node_422_1030", "cl_test_completed_root"),
        ("node_422_1023", "sv_auth_profile_root"),
    ],
    # Màn "Đề của tôi": tab Khám phá / Đã làm / tạo bộ kiểm tra
    "cl_test_my_tests_root": [
        ("node_422_2967", "cl_test_explore_root"),
        ("node_422_2971", "cl_test_completed_root"),
        ("node_422_2999", "cl_test_enter_questions_root"),
        ("node_422_2962", "sv_auth_profile_root"),
    ],
    # Màn "Đã làm": tab Khám phá / Bài của tôi
    "cl_test_completed_root": [
        ("node_422_3010", "cl_test_explore_root"),
        ("node_422_3012", "cl_test_my_tests_root"),
        ("node_422_3005", "sv_auth_profile_root"),
    ],
    # Chi tiết đề -> bắt đầu làm
    "cl_test_details_root": [
        ("node_422_1191", "cl_test_taking_root"),
        ("node_422_1195", "cl_test_explore_root"),
    ],
    # Đang làm bài
    "cl_test_taking_root": [
        ("node_422_1035", "cl_test_details_root"),
        ("node_422_1048", "cl_test_question_list_root"),
        ("node_422_1046", "cl_test_results_root"),
    ],
    # Sơ đồ câu hỏi -> quay lại bài đang làm
    "cl_test_question_list_root": [
        ("node_422_1147", "cl_test_taking_root"),
        ("node_422_1148", "cl_test_taking_root"),
    ],
    # Kết quả
    "cl_test_results_root": [
        ("node_422_1246", "cl_test_review_wrong_root"),
        ("node_422_1247", "cl_test_details_root"),
        ("node_422_1248", "cl_test_explore_root"),
    ],
    # Xem câu sai
    "cl_test_review_wrong_root": [
        ("node_422_1219", "cl_test_taking_root"),
        ("node_422_1220", "cl_test_results_root"),
    ],
    # Cài đặt đề -> xuất bản / sửa cài đặt
    "cl_test_settings_root": [
        ("node_422_2855", "cl_test_details_root"),
        ("node_422_2886", "cl_test_details_root"),
    ],
    "cl_test_edit_settings_root": [
        ("node_422_4104", "cl_test_settings_root"),
        ("node_422_4108", "cl_test_settings_root"),
        ("node_422_4143", "cl_test_settings_root"),
    ],
    # Nhập câu hỏi
    "cl_test_enter_questions_root": [
        ("node_422_2801", "cl_test_my_tests_root"),
        ("node_422_2820", "cl_test_enter_manual_root"),
        ("node_422_2822", "cl_test_settings_root"),
    ],
    "cl_test_enter_manual_root": [
        ("node_422_137", "cl_test_enter_questions_root"),
        ("node_422_101", "cl_test_enter_questions_root"),
    ],

    # ---- 3. Flashcard -------------------------------------------
    # Thư viện -> chi tiết bộ thẻ
    "cl_flashcard_lib_root": [
        ("cl_flashcard_set_root", "cl_flashcard_set_root"),
    ],

    # ---- 5. Nhóm -----------------------------------------------
    # Bấm vào thẻ nhóm (include s05_group_set_fragment) để vào chi tiết
    "cl_group_rooms_root": [
        ("cl_group_set_root", "cl_group_details_root"),
    ],


    # ---- 12. Cuộc gọi -------------------------------------------
    # Chia sẻ màn hình trong nhóm -> vào phòng gọi
    "cl_group_details_root": [
        ("btn_group_share", "cl_meeting_room_root"),
    ],
    "cl_meeting_room_root": [
        ("btn_meeting_leave", "cl_group_details_root"),
    ],
    "cl_meeting_devices_root": [
        ("btn_meeting_save_return", "cl_meeting_room_root"),
    ],

    # ---- 13. Thông báo ------------------------------------------
    "cl_notifications_center_root": [
        ("btn_notifications_settings", "cl_notifications_settings_root"),
    ],
    "cl_notifications_settings_root": [
        ("btn_back", "cl_notifications_center_root"),
    ],
}


def find_view_in_layout(layout_path, view_id):
    """True khi layout co view mang id nay."""
    if not os.path.isfile(layout_path):
        return False
    s = io.open(layout_path, encoding="utf-8", errors="replace").read()
    return f'@+id/{view_id}"' in s


def main():
    data = json.load(io.open(REGISTRY, encoding="utf-8"))
    by_id = {s["id"]: s for s in data}
    ids = set(by_id)

    added = 0
    problems = []

    for source, pairs in NEW_ROUTES.items():
        spec = by_id.get(source)
        if spec is None:
            problems.append(f"spec nguon khong ton tai: {source}")
            continue

        existing = {r["view"] for r in spec["routes"]}
        layout_path = os.path.join(LAYOUT, spec["layout"] + ".xml")

        for view, target in pairs:
            if target not in ids:
                problems.append(f"{source}: target khong ton tai {target}")
                continue
            if view in existing:
                continue
            if not find_view_in_layout(layout_path, view):
                problems.append(
                    f"{source}: KHONG co view {view} trong {spec['layout']}.xml")
                continue

            spec["routes"].append({
                "view": view,
                "target": target,
                "action": "navigate",
                "label": "static sample flow",
            })
            existing.add(view)
            added += 1
            print(f"  {source:32s} {view:30s} -> {target}")

    print(f"\nthem {added} route")

    if problems:
        print("\n=== VAN DE:")
        for p in problems:
            print("  " + p)

    if not WRITE:
        print("\n(chay lai voi --write)")
        return

    io.open(REGISTRY, "w", encoding="utf-8", newline="\n").write(
        json.dumps(data, ensure_ascii=False, indent=2) + "\n")
    print("da ghi")


if __name__ == "__main__":
    main()