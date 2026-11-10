import json
import sys
sys.stdout.reconfigure(encoding='utf-8')

with open("app/StudyY/app/src/main/assets/screen_registry.json", "r", encoding="utf-8") as f:
    screens = json.load(f)

bad_ids = [
    "cl_flashcard_set_root",
    "node_i422_1032_422_3916",
    "tv_question_number",
    "cl_group_member_box_root",
    "cl_group_set_root",
    "ll_mission_recurrence_root",
    "node_422_184",
    "node_422_2157",
    "node_422_1925",
    "node_422_293",
    "node_422_1849",
    "node_422_1853"
]

for s in screens:
    if s["id"] in bad_ids:
        print(f"ID: {s['id']}")
        print(f"  Name: {s.get('name')}")
        print(f"  Module: {s.get('module')}")
        print(f"  Layout: {s.get('layout')}")
        print(f"  Kind: {s.get('kind')}")
        print(f"  Routes: {s.get('routes')}")
        print()
