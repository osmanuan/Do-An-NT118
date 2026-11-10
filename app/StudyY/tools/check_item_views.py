import xml.etree.ElementTree as ET
from pathlib import Path

LAYOUT_DIR = Path("app/StudyY/app/src/main/res/layout")

checks = {
    "s03_flashcard_set_item": ["cl_flashcard_set_root"],
    "s11_message_state_item": ["node_422_145", "node_422_186"],
    "s11_message_send_item": ["node_422_2121", "node_422_2158", "node_422_2160", "node_422_2162"],
    "s12_meeting_screen_share_item": ["node_422_1921", "node_422_1933", "node_422_1942", "node_422_1943", "node_422_1952"],
    "s12_meeting_menu_item": ["node_422_295", "node_422_297"],
}

for layout_name, view_ids in checks.items():
    xml_path = LAYOUT_DIR / f"{layout_name}.xml"
    if not xml_path.exists():
        print(f"Layout {xml_path} does not exist!")
        continue
    tree = ET.parse(xml_path)
    root = tree.getroot()
    ids = set()
    for elem in root.iter():
        elem_id = elem.attrib.get("{http://schemas.android.com/apk/res/android}id") or elem.attrib.get("android:id")
        if elem_id:
            ids.add(elem_id.replace("@+id/", "").replace("@id/", ""))
    
    print(f"Layout {layout_name}.xml:")
    for vid in view_ids:
        found = vid in ids
        print(f"  view '{vid}': {'FOUND' if found else 'MISSING'}")
