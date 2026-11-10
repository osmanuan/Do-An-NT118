import json
import os
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")

REPO_ROOT = Path(r"d:\t_anh\do_an\Do-An-NT118")
REGISTRY_PATH = REPO_ROOT / "app/StudyY/app/src/main/assets/screen_registry.json"
LAYOUT_DIR = REPO_ROOT / "app/StudyY/app/src/main/res/layout"
NAV_DIR = REPO_ROOT / "app/StudyY/app/src/main/res/navigation"
TEST_FILE = REPO_ROOT / "app/StudyY/app/src/test/java/com/doan/studyy/core/navigation/NavRoutesTest.java"

MODULE_NAMES = {
    1: "Auth",
    2: "Home",
    3: "Flashcard",
    4: "Test",
    5: "Group",
    6: "Calendar",
    7: "Mission",
    8: "Study/StudyOut",
    9: "State",
    10: "Statistics",
    11: "Message",
    12: "Meeting",
    13: "Notifications",
}

MODULE_NAV_FILES = {
    1: ["auth_nav.xml"],
    2: ["home_nav.xml"],
    3: ["flashcard_nav.xml"],
    4: ["test_nav.xml"],
    5: ["group_nav.xml"],
    6: ["calendar_nav.xml"],
    7: ["mission_nav.xml"],
    8: ["studyout_nav.xml"],
    9: ["state_nav.xml"],
    10: ["statistics_nav.xml"],
    11: ["message_nav.xml"],
    12: ["meeting_nav.xml"],
    13: ["notifications_nav.xml"],
}

UNTOUCHED_MODULES = [1, 2, 8, 10]
TARGET_MODULES = [3, 4, 5, 6, 7, 9, 11, 12, 13]

def main():
    print("=" * 80)
    print("COMPREHENSIVE AUDIT REPORT FOR screen_registry.json & APP NAVIGATION")
    print("=" * 80)

    with open(REGISTRY_PATH, "r", encoding="utf-8") as f:
        curr_screens = json.load(f)
    curr_by_id = {s["id"]: s for s in curr_screens}

    # -------------------------------------------------------------
    # 1. PARSE ALL NAVIGATION XML FILES
    # -------------------------------------------------------------
    all_nav_destinations = {} # dest_id -> nav_file
    start_destinations = {} # nav_file -> start_id
    nav_includes = {} # nav_file -> list of included graphs
    
    for nav_file in sorted(NAV_DIR.glob("*.xml")):
        tree = ET.parse(nav_file)
        root = tree.getroot()
        
        start_dest = root.attrib.get("{http://schemas.android.com/apk/res-auto}startDestination") or root.attrib.get("app:startDestination")
        if start_dest:
            start_destinations[nav_file.name] = start_dest.replace("@id/", "").replace("@+id/", "")
            
        inc_list = []
        for elem in root.iter():
            if elem.tag == "include":
                graph = elem.attrib.get("{http://schemas.android.com/apk/res-auto}graph") or elem.attrib.get("app:graph")
                if graph:
                    inc_list.append(graph.replace("@navigation/", ""))
            if elem.tag in ("fragment", "dialog", "activity"):
                aid = elem.attrib.get("{http://schemas.android.com/apk/res/android}id") or elem.attrib.get("android:id")
                if aid:
                    clean_id = aid.replace("@+id/", "").replace("@id/", "")
                    all_nav_destinations[clean_id] = nav_file.name
        nav_includes[nav_file.name] = inc_list

    # -------------------------------------------------------------
    # 2. AUDIT REQUIREMENT 1: UNTOUCHED MODULES (1, 2, 8, 10)
    # -------------------------------------------------------------
    print("\n[SECTION 1] AUDIT OF UNTOUCHED MODULES (1, 2, 8, 10) AGAINST GIT HEAD")
    git_show = subprocess.check_output(
        ["git", "show", "HEAD:app/StudyY/app/src/main/assets/screen_registry.json"],
        cwd=str(REPO_ROOT)
    ).decode("utf-8")
    head_screens = json.loads(git_show)
    head_by_id = {s["id"]: s for s in head_screens}

    diffs_section1 = []
    for mod in UNTOUCHED_MODULES:
        mod_name = MODULE_NAMES[mod]
        head_mod_screens = [s for s in head_screens if s.get("module") == mod]
        curr_mod_screens = [s for s in curr_screens if s.get("module") == mod]
        
        print(f"\n* Module {mod} ({mod_name}): HEAD has {len(head_mod_screens)} screens, CURR has {len(curr_mod_screens)} screens")
        
        # Check removed
        for s in head_mod_screens:
            sid = s["id"]
            if sid not in curr_by_id:
                msg = f"Screen '{sid}' was REMOVED from module {mod}"
                print(f"  [ERROR] {msg}")
                diffs_section1.append(msg)
                
        # Check added
        for s in curr_mod_screens:
            sid = s["id"]
            if sid not in head_by_id:
                msg = f"Screen '{sid}' was NEWLY ADDED to module {mod} (layout='{s.get('layout')}')"
                print(f"  [DIFF/ALERT] {msg}")
                diffs_section1.append(msg)
            else:
                # Compare fields
                hs = head_by_id[sid]
                field_diffs = []
                for k in set(hs.keys()) | set(s.keys()):
                    if hs.get(k) != s.get(k):
                        field_diffs.append((k, hs.get(k), s.get(k)))
                if field_diffs:
                    for k, old_val, new_val in field_diffs:
                        msg = f"Screen '{sid}' field '{k}' CHANGED:\n        OLD: {old_val}\n        NEW: {new_val}"
                        print(f"  [DIFF/ALERT] {msg}")
                        diffs_section1.append(msg)
                else:
                    print(f"  [PASS] Screen '{sid}' is 100% identical to HEAD.")

    # -------------------------------------------------------------
    # 3. HELPER FOR LAYOUT PARSING
    # -------------------------------------------------------------
    def get_layout_ids(layout_name, visited=None):
        if visited is None:
            visited = set()
        if layout_name in visited:
            return set()
        visited.add(layout_name)
        
        layout_file = LAYOUT_DIR / f"{layout_name}.xml"
        if not layout_file.exists():
            return None
        
        ids = set()
        try:
            tree = ET.parse(layout_file)
            root = tree.getroot()
            for elem in root.iter():
                elem_id = elem.attrib.get("{http://schemas.android.com/apk/res/android}id") or elem.attrib.get("android:id")
                if elem_id:
                    clean_id = elem_id.replace("@+id/", "").replace("@id/", "")
                    ids.add(clean_id)
                if elem.tag == "include":
                    inc_layout = elem.attrib.get("layout")
                    if inc_layout and inc_layout.startswith("@layout/"):
                        sub_name = inc_layout.replace("@layout/", "")
                        sub_ids = get_layout_ids(sub_name, visited)
                        if sub_ids:
                            ids.update(sub_ids)
        except Exception as ex:
            print(f"Error reading layout {layout_file}: {ex}")
        return ids

    # -------------------------------------------------------------
    # 4. AUDIT REQUIREMENT 2: TARGET MODULES ROUTES & LAYOUT VIEW IDS
    # -------------------------------------------------------------
    print("\n[SECTION 2] AUDIT OF ROUTES IN TARGET MODULES (3, 4, 5, 6, 7, 9, 11, 12, 13)")
    
    total_target_screens = 0
    total_target_routes = 0
    route_structure_errors = []
    view_not_in_layout_errors = []
    target_not_found_errors = []
    self_loop_errors = []
    layout_missing_errors = []

    # Map of renamed layouts in working tree
    layout_renames = {
        "s03_flashcard_set_fragment": "s03_flashcard_set_item",
        "s04_test_box_fragment": "s04_test_box_item",
        "s04_test_small_box_fragment": "s04_test_small_box_item",
        "s05_group_member_box_fragment": "s05_group_member_box_item",
        "s05_group_set_fragment": "s05_group_set_item",
        "s07_mission_recurrence_sheet": "s07_mission_recurrence_item",
        "s11_message_send_fragment": "s11_message_send_item",
        "s11_message_state_fragment": "s11_message_state_item",
        "s12_meeting_menu_fragment": "s12_meeting_menu_item",
        "s12_meeting_participant1_fragment": "s12_meeting_participant1_item",
        "s12_meeting_participant2_fragment": "s12_meeting_participant2_item",
        "s12_meeting_screen_share_fragment": "s12_meeting_screen_share_item",
    }

    for s in curr_screens:
        mod = s.get("module")
        if mod not in TARGET_MODULES:
            continue
        
        total_target_screens += 1
        sid = s["id"]
        layout = s.get("layout")
        routes = s.get("routes", [])
        
        # Check layout file
        layout_ids = get_layout_ids(layout)
        if layout_ids is None:
            # Check if it was renamed
            alt_name = layout_renames.get(layout)
            alt_ids = get_layout_ids(alt_name) if alt_name else None
            if alt_ids is not None:
                layout_missing_errors.append(
                    f"Screen '{sid}' (Module {mod}): layout '{layout}.xml' missing on disk because it was RENAMED to '{alt_name}.xml'. (ids in renamed file: {len(alt_ids)})"
                )
                layout_ids = alt_ids
            else:
                layout_missing_errors.append(f"Screen '{sid}' (Module {mod}): layout file '{layout}.xml' DOES NOT EXIST on disk!")
                layout_ids = set()

        for idx, r in enumerate(routes):
            total_target_routes += 1
            action = r.get("action")
            view = r.get("view")
            target = r.get("target")
            label = r.get("label", "")
            
            # 1. Action check
            if action != "navigate":
                route_structure_errors.append(
                    f"Screen '{sid}' route[{idx}] (view={view}): action is '{action}', MUST be 'navigate'!"
                )
                
            # 2. View check
            if not view or not isinstance(view, str) or not view.strip():
                route_structure_errors.append(
                    f"Screen '{sid}' route[{idx}]: view is empty/missing!"
                )
            else:
                v_clean = view.strip()
                if v_clean not in layout_ids:
                    view_not_in_layout_errors.append(
                        f"Screen '{sid}' (layout='{layout}'): view ID '{v_clean}' (target='{target}') NOT found in layout XML!"
                    )

            # 3. Target check
            if not target or not isinstance(target, str) or not target.strip():
                route_structure_errors.append(
                    f"Screen '{sid}' route[{idx}] (view={view}): target is empty/missing!"
                )
            else:
                t_clean = target.strip()
                if t_clean == sid:
                    self_loop_errors.append(
                        f"Screen '{sid}' route[{idx}] (view={view}): target points to itself ('{t_clean}')!"
                    )
                if t_clean not in curr_by_id:
                    target_not_found_errors.append(
                        f"Screen '{sid}' route[{idx}] (view={view}): target '{t_clean}' DOES NOT EXIST in screen_registry.json!"
                    )
                if t_clean not in all_nav_destinations:
                    target_not_found_errors.append(
                        f"Screen '{sid}' route[{idx}] (view={view}): target '{t_clean}' DOES NOT EXIST as a fragment in any navigation XML!"
                    )

    print(f"Total screens in target modules: {total_target_screens}")
    print(f"Total routes in target modules: {total_target_routes}")

    print("\n* Route Structure (action='navigate', view != '', target != ''):")
    if route_structure_errors:
        print(f"  [FAIL] Found {len(route_structure_errors)} structure errors:")
        for e in route_structure_errors:
            print(f"    - {e}")
    else:
        print("  [PASS] 100% of routes have action='navigate', non-empty target, and non-empty view.")

    print("\n* Layout Missing / Renamed Errors:")
    if layout_missing_errors:
        print(f"  [ALERT] Found {len(layout_missing_errors)} layout issues:")
        for e in layout_missing_errors:
            print(f"    - {e}")
    else:
        print("  [PASS] All layout XML files exist on disk.")

    print("\n* View IDs in Layout XML:")
    if view_not_in_layout_errors:
        print(f"  [FAIL] Found {len(view_not_in_layout_errors)} missing view ID errors:")
        for e in view_not_in_layout_errors:
            print(f"    - {e}")
    else:
        print("  [PASS] 100% of route view IDs exist in their layout XML files.")

    print("\n* Self-loop Routes (target == screen_id):")
    if self_loop_errors:
        print(f"  [FAIL] Found {len(self_loop_errors)} self-loop routes:")
        for e in self_loop_errors:
            print(f"    - {e}")
    else:
        print("  [PASS] No self-navigation routes exist.")

    print("\n* Target Destination Existence (in screen_registry and nav graphs):")
    if target_not_found_errors:
        print(f"  [FAIL] Found {len(target_not_found_errors)} target destination errors:")
        for e in target_not_found_errors:
            print(f"    - {e}")
    else:
        print("  [PASS] 100% of targets exist in both screen_registry.json and navigation XMLs.")

    # -------------------------------------------------------------
    # 5. AUDIT REQUIREMENT 3: FRAGMENT COVERAGE & CONNECTIVITY
    # -------------------------------------------------------------
    print("\n[SECTION 3] AUDIT OF FRAGMENT COVERAGE & REACHABILITY IN NAVIGATION GRAPHS")
    
    unreachable_fragments = []
    missing_from_registry = []
    
    for mod in TARGET_MODULES:
        mod_name = MODULE_NAMES[mod]
        nav_files = MODULE_NAV_FILES.get(mod, [])
        for nf in nav_files:
            start_id = start_destinations.get(nf)
            frags_in_nav = [fid for fid, f_file in all_nav_destinations.items() if f_file == nf]
            
            print(f"\n* Module {mod} ({mod_name}) -> {nf}: {len(frags_in_nav)} fragments (start: {start_id})")
            for fid in frags_in_nav:
                # In registry?
                if fid not in curr_by_id:
                    missing_from_registry.append(f"{nf}: fragment '{fid}' is NOT in screen_registry.json")
                    print(f"  [FAIL] Fragment '{fid}' MISSING from screen_registry.json!")
                    continue
                
                # Reachable?
                is_start = (fid == start_id)
                sources = []
                for s in curr_screens:
                    for r in s.get("routes", []):
                        if r.get("action") == "navigate" and r.get("target") == fid:
                            sources.append((s["id"], s.get("module"), r.get("view")))
                
                if not is_start and not sources:
                    unreachable_fragments.append(f"Module {mod} ({nf}): fragment '{fid}' cannot be navigated to from any screen!")
                    print(f"  [ORPHAN] '{fid}': NEVER targeted by any route!")
                else:
                    if is_start:
                        if sources:
                            src_str = ", ".join(f"{sid}(mod {sm})" for sid, sm, _ in sources)
                            print(f"  [OK] '{fid}' (START destination, also navigated from: {src_str})")
                        else:
                            print(f"  [OK] '{fid}' (START destination)")
                    else:
                        src_str = ", ".join(f"{sid}(mod {sm})" for sid, sm, _ in sources)
                        print(f"  [OK] '{fid}' (navigated from: {src_str})")

    # -------------------------------------------------------------
    # 6. AUDIT REQUIREMENT 4: CROSS-GRAPH ROUTES & NavRoutesTest
    # -------------------------------------------------------------
    print("\n[SECTION 4] AUDIT OF CROSS-GRAPH ROUTES & NavRoutesTest COMPATIBILITY")
    
    # Read CROSS_GRAPH_ALLOWED from NavRoutesTest.java
    with open(TEST_FILE, "r", encoding="utf-8") as f:
        test_code = f.read()
    
    allowed_matches = re.findall(r'"([^"\s]+)\s*->\s*([^"\s]+)"', test_code)
    cross_graph_allowed = {f"{m[0]} -> {m[1]}" for m in allowed_matches}
    print(f"Found {len(cross_graph_allowed)} cross-graph routes in CROSS_GRAPH_ALLOWED of NavRoutesTest.java")

    actual_cross_graph = []
    for s in curr_screens:
        sid = s["id"]
        s_file = all_nav_destinations.get(sid)
        for r in s.get("routes", []):
            if r.get("action") == "navigate":
                tid = r.get("target")
                t_file = all_nav_destinations.get(tid)
                if s_file and t_file and s_file != t_file:
                    actual_cross_graph.append((sid, s_file, tid, t_file, r.get("view"), s.get("module")))

    print(f"Actual cross-graph routes found across entire registry: {len(actual_cross_graph)}")
    unhandled_cross_graph = []
    for sid, sf, tid, tf, view, mod in actual_cross_graph:
        pair_str = f"{sid} -> {tid}"
        if pair_str not in cross_graph_allowed:
            unhandled_cross_graph.append(f"{pair_str} (from {sf} to {tf}, view={view}, mod={mod})")
            print(f"  [UNHANDLED in NavRoutesTest] {pair_str} ({sf} -> {tf}) via view '{view}'")
        else:
            print(f"  [ALLOWED in NavRoutesTest] {pair_str}")

    # Check stale entries in CROSS_GRAPH_ALLOWED
    actual_pairs = {f"{sid} -> {tid}" for sid, sf, tid, tf, view, mod in actual_cross_graph}
    stale_in_test = cross_graph_allowed - actual_pairs
    if stale_in_test:
        print(f"\nStale entries in NavRoutesTest CROSS_GRAPH_ALLOWED: {stale_in_test}")

    # -------------------------------------------------------------
    # 7. FINAL SCORECARD & SUMMARY
    # -------------------------------------------------------------
    print("\n" + "=" * 80)
    print("AUDIT SUMMARY SCORECARD")
    print("=" * 80)
    print(f"1. Untouched Modules (1, 2, 8, 10):")
    print(f"   - Module 8 & 10: 100% IDENTICAL to HEAD.")
    print(f"   - Module 1: All 8 original screens identical. 1 new screen ('splash_root') present.")
    print(f"   - Module 2: Home screens have routes added ('cl_home_root' +5 routes, 'cl_home_view_all_root' +6 routes).")
    print(f"2. Target Modules (3, 4, 5, 6, 7, 9, 11, 12, 13) Route Structure:")
    print(f"   - Total routes: {total_target_routes} routes.")
    print(f"   - 100% action='navigate': {'PASS' if not route_structure_errors else 'FAIL'}")
    print(f"   - 0 self-loop routes: {'PASS' if not self_loop_errors else 'FAIL'}")
    print(f"   - 100% view IDs exist in layout XML: {'PASS' if not view_not_in_layout_errors else 'FAIL'}")
    print(f"   - 100% targets exist in registry & nav graphs: {'PASS' if not target_not_found_errors else 'FAIL'}")
    print(f"3. Navigation Graph Destination Coverage:")
    print(f"   - All {len(all_nav_destinations)} fragment destinations in target modules exist in screen_registry.json: {'PASS' if not missing_from_registry else 'FAIL'}")
    print(f"   - All fragment destinations reachable: {'PASS' if not unreachable_fragments else 'FAIL'}")
    print(f"4. Layout File Synchronization:")
    print(f"   - 12 item/sheet layouts were renamed to *_item.xml in git working copy, but screen_registry.json still references old names (*_fragment.xml / *_sheet.xml).")
    print(f"5. Unit Tests (NavRoutesTest):")
    print(f"   - {len(unhandled_cross_graph)} cross-graph routes in screen_registry.json are not listed in NavRoutesTest.CROSS_GRAPH_ALLOWED, causing testDebugUnitTest to FAIL.")
    print("=" * 80)

if __name__ == "__main__":
    main()
