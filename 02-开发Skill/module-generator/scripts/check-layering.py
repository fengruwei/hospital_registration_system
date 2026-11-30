# -*- coding: utf-8 -*-
"""校验四层架构依赖方向：controller -> application -> domain <- infrastructure

医院挂号管理系统专用分层校验脚本（无第三方依赖）。
用法：python3 check-layering.py [backend/src/main/java 根目录]

校验规则（对应架构设计说明书 3.3 节 R-01~R-04）：
  层依赖（跨层）：
    - controller 只能依赖 application / domain / common
    - application 只能依赖 domain / common
    - domain 只能依赖 common（禁止任何框架）
    - infrastructure 只能依赖 domain / common
  框架依赖（domain 层禁止）：
    - domain 层禁止 org.springframework / com.baomidou / javax.servlet 等
"""
import re
import sys
from pathlib import Path

ROOT = Path(sys.argv[1] if len(sys.argv) > 1 else 'backend/src/main/java')

# 层 → 允许依赖的层
ALLOWED_LAYER = {
    'controller':     {'controller', 'application', 'domain', 'common'},
    'application':    {'application', 'domain', 'common'},
    'domain':         {'domain', 'common'},
    'infrastructure': {'infrastructure', 'domain', 'common'},
}

# domain 层禁止出现的框架包前缀（对应 R-02）
FORBIDDEN_IMPORT = {
    'domain': [
        'org.springframework',
        'com.baomidou',
        'javax.servlet',
        'jakarta.servlet',
        'org.apache.ibatis',
    ],
}

# 已知的模块名（用于区分"模块"与"层"）
MODULES = {
    'auth', 'schedule', 'registration', 'visit',
    'message', 'statistics', 'app', 'common',
}

errors = []
checked = 0

PROJECT_IMPORT_RE = re.compile(
    r'^com\.hospital\.registration\.'
    r'(auth|schedule|registration|visit|message|statistics|app|common)\.'
    r'(controller|application|domain|infrastructure)(?:\.|$)'
)


def resolve_layer(path):
    """从目录任意层级识别所属架构层。"""
    for part in path.relative_to(ROOT).parts:
        if part in ALLOWED_LAYER:
            return part
    return None


for path in ROOT.rglob('*.java'):
    if 'test' in path.parts:
        continue
    layer = resolve_layer(path)
    if layer is None:
        continue
    checked += 1
    relative_path = path.relative_to(ROOT)
    src = path.read_text(encoding='utf-8')

    # 1. 校验跨层依赖
    for full_import in re.findall(r'import\s+([\w.]+);', src):
        match = PROJECT_IMPORT_RE.match(full_import)
        if not match:
            continue
        target_module = match.group(1)
        target_layer = match.group(2)
        if target_layer not in ALLOWED_LAYER[layer]:
            errors.append(
                f'{relative_path}: 层 {layer} 不允许依赖 '
                f'{target_module}.{target_layer}'
            )

    # 2. 校验 domain 层框架依赖
    for bad in FORBIDDEN_IMPORT.get(layer, []):
        if bad in src:
            errors.append(
                f'{relative_path}: 层 {layer} 禁止引入 {bad}'
            )

print(f'已检查 {checked} 个 Java 文件')
if errors:
    print('❌ 架构约束校验未通过：')
    for e in errors:
        print('  -', e)
    sys.exit(1)
print('✅ 架构约束校验通过')
