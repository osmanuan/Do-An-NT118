import json
import os
import re
import subprocess
import xml.etree.ElementTree as ET
from pathlib import Path

REPO_ROOT = Path(r"d:\t_anh\do_an\Do-An-NT118")
REGISTRY_PATH = REPO_ROOT / "app/StudyY/app/src/main/assets/screen_registry.json"
LAYOUT_DIR = REPO_ROOT / "app/StudyY/app/src/main/res/layout"
NAV_DIR = REPO_ROOT / "app/StudyY/app/src/main/res/navigation"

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

def run_audit():
    print("=" * 60)
    print("STARTING AUDIT OF screen_registry.json")
    print("=" * 60)
    
    # 1. Load current registry
    with open(REGISTRY_PATH, "r", encoding="utf-8") as f:
        curr_screens = json.load(f)
    
    curr_by_id = {s["id"]: s for s in curr_screens}
    print(f"Total screens in current screen_registry.json: {len(curr_screens)}")
    
    # Check 1: Untouched modules (1, 2, 8, 10) compared to Git HEAD
    print("\n--- CHECK 1: Verifying Untouched Modules (1, 2, 8, 10) against HEAD ---")
    try:
        git_show = subprocess.check_output(
            ["git", "show", "HEAD:app/StudyY/app/src/main/assets/screen_registry.json"],
            cwd=str(REPO_ROOT)
        ).decode("utf-8")
        head_screens = json.loads(git_show)
        head_by_id = {s["id"]: s for s in head_screens}
        
        untouched_errors = []
        for sid, s in curr_by_id.items():
            if s.get("module") in UNTOUCHED_MODULES:
                if sid not in head_by_id:
                    untouched_errors.append(f"Unexpected new screen in module {s.get('module')}: {sid}")
                elif s != head_by_id[sid]:
                    untouched_errors.append(f"Unintended modification in module {s.get('module')}, screen {sid}")
        
        for sid, s in head_by_id.items():
            if s.get("module") in UNTOUCHED_MODULES:
                if sid not in curr_by_id:
                    untouched_errors.append(f"Missing screen from HEAD in module {s.get('module')}: {sid}")
                    
        if untouched_errors:
            print("FAILED: Changes detected in untouched modules:")
            for err in untouched_errors:
                print(f"  - {err}")
        else:
            print("PASSED: Modules 1, 2, 8, 10 are completely identical to HEAD.")
    except Exception as e:
        print(f"ERROR checking git HEAD: {e}")

    # Collect all nav destinations across all navigation files
    all_nav_destinations = set()
    nav_fragments_by_file = {}
    start_destinations = {}
    
    for nav_file in NAV_DIR.glob("*.xml"):
        tree = ET.parse(nav_file)
        root = tree.getroot()
        start_dest = root.attrib.get("{http://schemas.android.com/apk/res-auto}startDestination") or root.attrib.get("app:startDestination")
        if start_dest:
            clean_start = start_dest.replace("@id/", "").replace("@+id/", "")
            start_destinations[nav_file.name] = clean_start
        
        frags = []
        for elem in root.iter():
            if elem.tag in ("fragment", "dialog", "activity"):
                android_id = elem.attrib.get("{http://schemas.android.com/apk/res/android}id") or elem.attrib.get("android:id")
                if android_id:
                    clean_id = android_id.replace("@+id/", "").replace("@id/", "")
                    frags.append(clean_id)
                    all_nav_destinations.add(clean_id)
        nav_fragments_by_file[nav_file.name] = frags

    print(f"\nTotal nav destinations discovered in navigation XMLs: {len(all_nav_destinations)}")

    # Function to extract view IDs from layout XML (including nested <include>)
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
                # Check <include layout="@layout/..."/>
                if elem.tag == "include":
                    inc_layout = elem.attrib.get("layout")
                    if inc_layout and inc_layout.startswith("@layout/"):
                        sub_name = inc_layout.replace("@layout/", "")
                        sub_ids = get_layout_ids(sub_name, visited)
                        if sub_ids:
                            ids.update(sub_ids)
        except Exception as ex:
            print(f"Error parsing layout {layout_file}: {ex}")
        return ids

    # Check 2: Route rules for target modules
    print("\n--- CHECK 2: Route Validation for Target Modules (3, 4, 5, 6, 7, 9, 11, 12, 13) ---")
    route_errors = []
    view_id_errors = []
    target_errors = []
    self_nav_errors = []
    
    all_targets_hit = set()
    total_routes_checked = 0

    for s in curr_screens:
        mod = s.get("module")
        sid = s.get("id")
        layout = s.get("layout")
        routes = s.get("routes", [])
        
        if mod not in TARGET_MODULES:
            continue
        
        layout_ids = get_layout_ids(layout)
        if layout_ids is None:
            route_errors.append(f"Screen {sid} (Module {mod}): Layout file '{layout}.xml' not found!")
            continue

        for r_idx, r in enumerate(routes):
            total_routes_checked += 1
            action = r.get("action")
            target = r.get("target")
            view = r.get("view")
            
            # Action must be navigate
            if action != "navigate":
                route_errors.append(f"Screen {sid} (Module {mod}) route[{r_idx}]: action is '{action}', expected 'navigate'")
            
            # View cannot be empty
            if not view or not isinstance(view, str) or not view.strip():
                route_errors.append(f"Screen {sid} (Module {mod}) route[{r_idx}]: view is empty or missing")
            else:
                view_clean = view.strip()
                # Check view exists in layout XML
                if view_clean not in layout_ids:
                    view_id_errors.append(f"Screen {sid} (Module {mod}, layout={layout}): view id '{view_clean}' NOT found in layout XML")

            # Target cannot be empty
            if not target or not isinstance(target, str) or not target.strip():
                route_errors.append(f"Screen {sid} (Module {mod}) route[{r_idx}]: target is empty or missing")
            else:
                target_clean = target.strip()
                all_targets_hit.add(target_clean)
                
                # Check self navigation
                if target_clean == sid:
                    self_nav_errors.append(f"Screen {sid} (Module {mod}) route[{r_idx}]: target points to itself ('{target_clean}')")
                
                # Check target exists in screen_registry.json
                if target_clean not in curr_by_id:
                    target_errors.append(f"Screen {sid} (Module {mod}) route[{r_idx}]: target '{target_clean}' NOT found in screen_registry.json")
                
                # Check target exists in navigation graph
                if target_clean not in all_nav_destinations:
                    target_errors.append(f"Screen {sid} (Module {mod}) route[{r_idx}]: target '{target_clean}' NOT found in any navigation graph XML")

    print(f"Total routes verified in target modules: {total_routes_checked}")
    
    if route_errors:
        print(f"FAILED: {len(route_errors)} route format errors:")
        for e in route_errors:
            print(f"  - {e}")
    else:
        print("PASSED: All routes have action='navigate', non-empty target, non-empty view.")

    if view_id_errors:
        print(f"FAILED: {len(view_id_errors)} view ID errors (view not found in layout XML):")
        for e in view_id_errors:
            print(f"  - {e}")
    else:
        print("PASSED: 100% of route view IDs exist in their respective layout XML files.")

    if self_nav_errors:
        print(f"FAILED: {len(self_nav_errors)} self-navigation errors (target == screen_id):")
        for e in self_nav_errors:
            print(f"  - {e}")
    else:
        print("PASSED: No self-navigation routes found.")

    if target_errors:
        print(f"FAILED: {len(target_errors)} target destination errors:")
        for e in target_errors:
            print(f"  - {e}")
    else:
        print("PASSED: 100% of route targets exist in screen_registry.json and navigation XMLs.")

    # Check 3: Check all fragments in each target module are connected / navigated to
    print("\n--- CHECK 3: Checking Navigation Destination Coverage & Connectivity ---")
    connectivity_issues = []
    
    for mod in TARGET_MODULES:
        nav_files = MODULE_NAV_FILES.get(mod, [])
        for nf in nav_files:
            frags = nav_fragments_by_file.get(nf, [])
            start_dest = start_destinations.get(nf)
            
            print(f"\nModule {mod} ({nf}): startDestination = {start_dest}, fragments = {len(frags)}")
            for frag_id in frags:
                # Is fragment in screen_registry?
                in_registry = frag_id in curr_by_id
                if not in_registry:
                    connectivity_issues.append(f"Module {mod} ({nf}): fragment '{frag_id}' is defined in nav graph but MISSING from screen_registry.json!")
                
                # Is it reachable?
                is_start = (frag_id == start_dest)
                targeted_by = [s["id"] for s in curr_screens if any(r.get("target") == frag_id for r in s.get("routes", []))]
                
                if not is_start and not targeted_by:
                    connectivity_issues.append(f"Module {mod} ({nf}): fragment '{frag_id}' is NOT startDestination AND NOT targeted by any route in screen_registry!")
                else:
                    reach_info = f"start destination" if is_start else f"navigated from: {targeted_by}"
                    print(f"  [OK] {frag_id} -> {reach_info}")

    if connectivity_issues:
        print(f"\nFAILED: {len(connectivity_issues)} connectivity issues:")
        for c in connectivity_issues:
            print(f"  - {c}")
    else:
        print("\nPASSED: All fragment destinations in all target modules are reachable and present in screen_registry.json.")

    # Check 4: Check if any screens in target modules in screen_registry are NOT in navigation graph
    print("\n--- CHECK 4: Check if screens in screen_registry exist in nav graphs ---")
    unregistered_nav_screens = []
    for s in curr_screens:
        mod = s.get("module")
        sid = s.get("id")
        if mod in TARGET_MODULES:
            if sid not in all_nav_destinations:
                unregistered_nav_screens.append(f"Module {mod} screen '{sid}' is in screen_registry.json but NOT in any navigation graph XML!")
    
    if unregistered_nav_screens:
        print(f"WARNING / NOTICE: {len(unregistered_nav_screens)} screens not in nav graphs:")
        for u in unregistered_nav_screens:
            print(f"  - {u}")
    else:
        print("PASSED: All screens in target modules in screen_registry are registered as destinations in nav graphs.")

    # Overall Summary
    total_issues = (
        len(untouched_errors if 'untouched_errors' in locals() else []) +
        len(route_errors) +
        len(view_id_errors) +
        len(self_nav_errors) +
        len(target_errors) +
        len(connectivity_issues)
    )
    
    print("\n" + "=" * 60)
    print(f"AUDIT SUMMARY: Total Critical Issues Found = {total_issues}")
    print("=" * 60)
    return total_issues

if __name__ == "__main__":
    import sys
    sys.exit(run_audit())
