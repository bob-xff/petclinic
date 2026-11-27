from pathlib import Path
import re

ROOT = Path(__file__).resolve().parent.parent
schema_src = ROOT / 'docs' / 'schema.sql'
schema_out = ROOT / 'petclinic-server' / 'src' / 'main' / 'resources' / 'db' / 'schema-h2.sql'

with open(schema_src, 'r', encoding='utf-8') as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    stripped = line.strip()
    if stripped.startswith('CREATE DATABASE') or stripped.startswith('USE ') or stripped.startswith('SET NAMES '):
        continue
    if 'SET FOREIGN_KEY_CHECKS = 0;' in stripped:
        new_lines.append('SET REFERENTIAL_INTEGRITY FALSE;\n')
        continue
    if 'SET FOREIGN_KEY_CHECKS = 1;' in stripped:
        new_lines.append('SET REFERENTIAL_INTEGRITY TRUE;\n')
        continue

    if stripped.startswith('KEY ') or stripped.startswith('KEY`'):
        continue

    line = line.replace('BIGINT UNSIGNED', 'BIGINT').replace('INT UNSIGNED', 'INT').replace('TINYINT UNSIGNED', 'TINYINT')

    if re.search(r'\)\s*ENGINE\s*=\s*InnoDB', line):
        line = re.sub(r'\)\s*ENGINE\s*=\s*InnoDB[^;]*;', ');', line)

    line = re.sub(r"DATE_ADD\(CURRENT_DATE\(\),\s*INTERVAL\s*1\s*DAY\)", "'2026-11-20'", line, flags=re.IGNORECASE)
    line = re.sub(r"DATE_ADD\(CURRENT_DATE\(\),\s*INTERVAL\s*7\s*DAY\)", "'2026-11-26'", line, flags=re.IGNORECASE)
    line = re.sub(r"DATE_SUB\(CURRENT_DATE\(\),\s*INTERVAL\s*21\s*DAY\)", "'2026-10-29'", line, flags=re.IGNORECASE)
    line = re.sub(r"DATE_SUB\(CURRENT_DATE\(\),\s*INTERVAL\s*14\s*DAY\)", "'2026-11-05'", line, flags=re.IGNORECASE)

    new_lines.append(line)

content = ''.join(new_lines)
content = re.sub(r"(CREATE TABLE `pet_owner`[\s\S]*?UNIQUE KEY `)uk_user_id(`)", r"\1uk_owner_user_id\2", content)
content = re.sub(r"(CREATE TABLE `clinic_review`[\s\S]*?UNIQUE KEY `)uk_visit_id(`)", r"\1uk_review_visit_id\2", content)
content = re.sub(r',\s*(\r?\n\s*\);)', r'\1', content)

with open(schema_out, 'w', encoding='utf-8') as f:
    f.write(content)

print(f'Generated clean {schema_out} successfully!')
