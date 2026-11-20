import re

with open(r'c:\Users\hwff\Desktop\web实训项目\petclinic\docs\schema.sql', 'r', encoding='utf-8') as f:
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
    
    # 彻底忽略所有普通 KEY `idx_...` 行
    if stripped.startswith('KEY ') or stripped.startswith('KEY`'):
        continue
    
    # 替换 UNSIGNED
    line = line.replace('BIGINT UNSIGNED', 'BIGINT').replace('INT UNSIGNED', 'INT').replace('TINYINT UNSIGNED', 'TINYINT')
    
    # 替换表结尾 ) ENGINE=InnoDB ... ; 为 );
    if re.search(r'\)\s*ENGINE\s*=\s*InnoDB', line):
        line = re.sub(r'\)\s*ENGINE\s*=\s*InnoDB[^;]*;', ');', line)
    
    # 替换 DATE_ADD / DATE_SUB 为通用固定日期字面量
    line = re.sub(r"DATE_ADD\(CURRENT_DATE\(\),\s*INTERVAL\s*1\s*DAY\)", "'2026-11-20'", line, flags=re.IGNORECASE)
    line = re.sub(r"DATE_ADD\(CURRENT_DATE\(\),\s*INTERVAL\s*7\s*DAY\)", "'2026-11-26'", line, flags=re.IGNORECASE)
    line = re.sub(r"DATE_SUB\(CURRENT_DATE\(\),\s*INTERVAL\s*21\s*DAY\)", "'2026-10-29'", line, flags=re.IGNORECASE)
    line = re.sub(r"DATE_SUB\(CURRENT_DATE\(\),\s*INTERVAL\s*14\s*DAY\)", "'2026-11-05'", line, flags=re.IGNORECASE)
    
    new_lines.append(line)

content = ''.join(new_lines)

# 解决 UNIQUE KEY 重名问题 (全局唯一约束名称)
# 1. pet_owner 中的 uk_user_id -> uk_owner_user_id
content = re.sub(r"(CREATE TABLE `pet_owner`[\s\S]*?UNIQUE KEY `)uk_user_id(`)", r"\1uk_owner_user_id\2", content)
# 2. clinic_review 中的 uk_visit_id -> uk_review_visit_id
content = re.sub(r"(CREATE TABLE `clinic_review`[\s\S]*?UNIQUE KEY `)uk_visit_id(`)", r"\1uk_review_visit_id\2", content)

# 清理末尾多余逗号，如 col INT NOT NULL,\n); -> col INT NOT NULL\n);
content = re.sub(r',\s*(\r?\n\s*\);)', r'\1', content)

with open(r'c:\Users\hwff\Desktop\web实训项目\petclinic\petclinic-server\src\main\resources\db\schema-h2.sql', 'w', encoding='utf-8') as f:
    f.write(content)

print('Generated clean schema-h2.sql successfully!')
