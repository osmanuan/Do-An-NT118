import subprocess, json

head_json = subprocess.check_output(
    ['git', 'show', 'HEAD:app/StudyY/app/src/main/assets/screen_registry.json']
).decode('utf-8')
head_data = {s['id']: s for s in json.loads(head_json)}

with open('app/StudyY/app/src/main/assets/screen_registry.json', 'r', encoding='utf-8') as f:
    curr_data = {s['id']: s for s in json.load(f)}

print("=== CHECKING MODULE 8 ===")
mod8_ids = [sid for sid, s in head_data.items() if s['module'] == 8]
for sid in mod8_ids:
    if sid not in curr_data:
        print(f"Missing in curr: {sid}")
    elif head_data[sid] != curr_data[sid]:
        print(f"Changed in curr: {sid}")
    else:
        print(f"Identical: {sid}")

print("\n=== CHECKING MODULE 10 ===")
mod10_ids = [sid for sid, s in head_data.items() if s['module'] == 10]
for sid in mod10_ids:
    if sid not in curr_data:
        print(f"Missing in curr: {sid}")
    elif head_data[sid] != curr_data[sid]:
        print(f"Changed in curr: {sid}")
    else:
        print(f"Identical: {sid}")

print("\n=== CHECKING MODULE 1 ===")
mod1_ids = [sid for sid, s in head_data.items() if s['module'] == 1]
for sid in mod1_ids:
    if sid not in curr_data:
        print(f"Missing in curr: {sid}")
    elif head_data[sid] != curr_data[sid]:
        print(f"Changed in curr: {sid}")
    else:
        print(f"Identical: {sid}")
curr_mod1 = [sid for sid, s in curr_data.items() if s['module'] == 1 and sid not in head_data]
print(f"New screens in mod 1: {curr_mod1}")
