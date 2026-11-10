import json, sys
sys.stdout.reconfigure(encoding='utf-8')

with open("app/StudyY/app/src/main/assets/screen_registry.json", "r", encoding="utf-8") as f:
    screens = json.load(f)

bad_ids = {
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
}

print("Routes targeting any of the 12 item screens:")
for s in screens:
    for r in s.get("routes", []):
        if r.get("target") in bad_ids:
            print(f"  {s['id']} (route {r.get('view')}) -> {r.get('target')}")

print("\nRoutes originating from any of the 12 item screens:")
for s in screens:
    if s["id"] in bad_ids:
        for r in s.get("routes", []):
            print(f"  {s['id']} (view {r.get('view')}) -> {r.get('target')} [action={r.get('action')}]")
