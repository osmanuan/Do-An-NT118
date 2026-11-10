import subprocess
import json

head_json = subprocess.check_output(
    ['git', 'show', 'HEAD:app/StudyY/app/src/main/assets/screen_registry.json']
).decode('utf-8')

data = json.loads(head_json)
print(f"HEAD total screens: {len(data)}")

print("\nHEAD screens for modules 1 and 2:")
for s in data:
    if s.get("module") in [1, 2]:
        print(f"  mod {s.get('module')}: id='{s.get('id')}', layout='{s.get('layout')}', routes={len(s.get('routes', []))}")

with open("app/StudyY/app/src/main/assets/screen_registry.json", "r", encoding="utf-8") as f:
    curr = json.load(f)

print(f"\nCURR total screens: {len(curr)}")
print("CURR screens for modules 1 and 2:")
for s in curr:
    if s.get("module") in [1, 2]:
        print(f"  mod {s.get('module')}: id='{s.get('id')}', layout='{s.get('layout')}', routes={len(s.get('routes', []))}")
