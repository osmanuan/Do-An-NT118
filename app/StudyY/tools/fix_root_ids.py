"""Doi root id tho tu Figma thanh id nghiep vu.

Chi doi khi id do KHONG duoc tham chieu o bat ky file java/xml nao khac
(ngoai chinh layout cua no), de khong lam hong code dang chay.
"""

import glob
import io
import os
import re
import sys

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

MAIN = r"D:\temp\fe-connect\app\StudyY\app\src\main"
LAYOUT = os.path.join(MAIN, "res", "layout")

# (layout, id cu, id moi)
RENAMES = [
    ("s04_test_explore_fragment", "screen_root_422_983", "cl_test_explore_root"),
    ("s04_test_my_tests_fragment", "screen_root_422_2959", "cl_test_my_tests_root"),
    ("s04_test_completed_fragment", "screen_root_422_3003", "cl_test_completed_root"),
    ("s04_test_details_fragment", "screen_root_422_1186", "cl_test_details_root"),
    ("s04_test_taking_fragment", "screen_root_422_1033", "cl_test_taking_root"),
    ("s04_test_results_fragment", "screen_root_422_1221", "cl_test_results_root"),
    ("s04_test_review_wrong_fragment", "screen_root_422_1196", "cl_test_review_wrong_root"),
    ("s04_test_settings_fragment", "screen_root_422_2853", "cl_test_settings_root"),
    ("s04_test_edit_settings_fragment", "screen_root_422_4101", "cl_test_edit_settings_root"),
    ("s04_test_enter_manual_fragment", "screen_root_422_95", "cl_test_enter_manual_root"),
    ("s04_test_enter_questions_fragment", "screen_root_422_2799", "cl_test_enter_questions_root"),
    ("s04_test_question_list_fragment", "screen_root_422_1052", "cl_test_question_list_root"),
    ("s11_message_chat_fragment", "screen_root_422_2038", "cl_message_chat_root"),
    ("s12_meeting_room_fragment", "screen_root_422_1840", "cl_meeting_room_root"),
    ("s12_meeting_devices_fragment", "screen_root_422_1992", "cl_meeting_devices_root"),
    ("s13_notifications_center_fragment", "screen_root_422_2351", "cl_notifications_center_root"),
    ("s13_notifications_settings_fragment", "screen_root_422_2450", "cl_notifications_settings_root"),
]

WRITE = "--write" in sys.argv


def all_files():
    for pat in ("**/*.java", "**/*.xml", "**/*.json"):
        for p in glob.glob(os.path.join(MAIN, pat), recursive=True):
            yield p


def scan_references(old_id, own_layout_path):
    # Phai dung ranh gioi tu: "node_422_184" la chuoi con cua "node_422_1842"
    # nen tim theo chuoi thuong se bao dong gia.
    pattern = re.compile(r"(?<![A-Za-z0-9_])" + re.escape(old_id) + r"(?![A-Za-z0-9_])")
    hits = []
    for p in all_files():
        if os.path.abspath(p) == os.path.abspath(own_layout_path):
            continue
        s = io.open(p, encoding="utf-8", errors="replace").read()
        if pattern.search(s):
            hits.append(p.replace(MAIN + "\\", ""))
    return hits


print(f"{'LAYOUT':42s} {'ID CU':26s} THAM CHIEU")
print("-" * 100)
blocked = []
for lay, old, new in RENAMES:
    p = os.path.join(LAYOUT, lay + ".xml")
    if not os.path.isfile(p):
        print(f"{lay:42s} {old:26s} KHONG CO FILE")
        continue
    refs = scan_references(old, p)
    if refs:
        print(f"{lay:42s} {old:26s} {len(refs)} noi: {', '.join(refs[:2])}")
        blocked.append((lay, old, refs))
    else:
        print(f"{lay:42s} {old:26s} sach")

print(f"\n{len(RENAMES) - len(blocked)} doi duoc, {len(blocked)} bi chan")

if blocked:
    print("\n=== bi chan, can xu ly rieng:")
    for lay, old, refs in blocked:
        print(f"  {lay} ({old})")
        for r in refs:
            print(f"     {r}")
    sys.exit(0)

if not WRITE:
    print("\n(chay lai voi --write de doi)")
    sys.exit(0)

print("\n=== doi id")
for lay, old, new in RENAMES:
    p = os.path.join(LAYOUT, lay + ".xml")
    s = io.open(p, encoding="utf-8", errors="replace").read()
    n = s.count(f'@+id/{old}')
    s2 = s.replace(f'@+id/{old}', f'@+id/{new}')
    # tham chieu kieu @id/... trong cung file
    s2 = s2.replace(f'@id/{old}', f'@id/{new}')
    io.open(p, "w", encoding="utf-8", newline="\n").write(s2)
    print(f"  {lay:42s} {n} lan")