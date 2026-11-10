import subprocess, json
head_json = subprocess.check_output(
    ['git', 'show', 'HEAD:app/StudyY/app/src/main/assets/screen_registry.json']
).decode('utf-8')
data = json.loads(head_json)
print("HEAD modules:", sorted(list(set(s['module'] for s in data))))
for s in data:
    print(f"  module {s['module']}: {s['id']}")
