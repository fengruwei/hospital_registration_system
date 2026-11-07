# -*- coding: utf-8 -*-
"""扫描医院挂号管理系统的源码目录，输出模块清单与分层结构。

用途：架构文档反向同步（arch-doc-sync Skill）
用法：python3 scan-structure.py [backend 根目录]

输出内容：6 大模块 + app 启动模块的四层包结构 + Controller 数量。
"""
import os
import sys

ROOT = sys.argv[1] if len(sys.argv) > 1 else 'backend'

# 模块中文名映射（与设计说明书保持一致）
MODULE_NAMES = {
    'auth': '用户与权限管理',
    'schedule': '科室-医生排班管理',
    'registration': '预约挂号核心',
    'visit': '就诊记录管理',
    'message': '站内消息通知',
    'statistics': '数据统计看板',
    'app': '启动模块（全局配置）',
}

LAYERS = ['controller', 'application', 'domain', 'infrastructure']

print('=== 模块清单与分层结构 ===')
for base, dirs, files in os.walk(ROOT):
    # 只关注 src/main/java 下的 com/hospital/<module> 目录
    if 'src/main/java' not in base:
        continue
    parts = base.split(os.sep)
    if 'com' not in parts:
        continue
    # 定位 com/hospital 之后
    try:
        idx = parts.index('hospital')
    except ValueError:
        continue
    if len(parts) <= idx + 1:
        continue
    module = parts[idx + 1]
    if module not in MODULE_NAMES:
        continue
    layer = parts[idx + 2] if len(parts) > idx + 2 else None
    if layer in LAYERS:
        # 统计该层 java 文件数
        cnt = sum(1 for f in files if f.endswith('.java'))
        print(f'  [{MODULE_NAMES[module]}] {module}.{layer}: {cnt} 个类')

print('\n=== 对外接口统计（Controller） ===')
for base, dirs, files in os.walk(ROOT):
    if 'controller' not in base.split(os.sep):
        continue
    for f in files:
        if f.endswith('Controller.java'):
            print(f'  - {f}')
