# -*- coding: utf-8 -*-
"""扫描 Flyway 迁移脚本，输出数据表清单。

用途：架构文档反向同步（arch-doc-sync Skill）
用法：python3 scan-tables.py [backend 根目录]

输出内容：所有建表脚本中 CREATE TABLE 的表名，用于对照数据字典 18 张表。
"""
import os
import re
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else 'backend'

tables = []
for base, dirs, files in os.walk(ROOT):
    dirs[:] = [d for d in dirs if d != 'target']
    for f in files:
        if not f.endswith('.sql'):
            continue
        path = os.path.join(base, f)
        with open(path, encoding='utf-8') as fh:
            src = fh.read()
        for m in re.finditer(r'CREATE\s+TABLE\s+(?:IF\s+NOT\s+EXISTS\s+)?`?(\w+)`?', src, re.IGNORECASE):
            tables.append((f, m.group(1)))

unique_tables = []
seen = set()
for f, table in tables:
    if table not in seen:
        seen.add(table)
        unique_tables.append((f, table))
tables = unique_tables

print(f'=== 数据表清单（共 {len(tables)} 张） ===')
for f, t in tables:
    print(f'  [{f}] {t}')

print('\n=== 与数据字典对照提示 ===')
print('请确认上表与设计说明书 4.2 节数据字典的 18 张表一致：')
expected = [
    't_user', 't_role', 't_permission', 't_user_role', 't_role_permission',
    't_dept', 't_doctor', 't_schedule', 't_source', 't_registration',
    't_payment', 't_visit_record', 't_message', 't_stat_daily',
    't_message_campaign', 't_system_config', 't_operation_log',
    't_message_delivery_failure',
]
actual = {t for _, t in tables}
missing = [e for e in expected if e not in actual]
extra = [a for a in actual if a not in expected]
if missing:
    print(f'  ⚠️ 缺失表：{missing}')
if extra:
    print(f'  ⚠️ 多余表（需补进文档）：{extra}')
if not missing and not extra:
    print('  ✅ 与 18 张表完全一致')
