#!/usr/bin/env bash
# -*- coding: utf-8 -*-
# 医院挂号管理系统 · 项目脚手架初始化脚本
# 用途：一键创建 6 大模块 + app 启动模块的分层目录结构
# 用法：bash init-project.sh [项目根目录]   （默认 hospital-registration）

set -euo pipefail

ROOT="${1:-hospital-registration}"
BASE_PKG="com/hospital"

# 6 大业务模块 + 1 个启动模块
MODULES=(
  "auth"          # 用户与权限管理
  "schedule"      # 科室-医生排班管理
  "registration"  # 预约挂号核心
  "visit"         # 就诊记录管理
  "message"       # 站内消息通知
  "statistics"    # 数据统计看板
  "app"           # 启动模块（含全局配置）
)

LAYERS=("controller" "application" "domain" "infrastructure")

echo "==> 初始化项目：${ROOT}"

# 1. 创建后端目录
for m in "${MODULES[@]}"; do
  for l in "${LAYERS[@]}"; do
    dir="${ROOT}/backend/hospital-${m}/src/main/java/${BASE_PKG}/${m}/${l}"
    mkdir -p "${dir}"
  done
  # 资源目录（含 Flyway 迁移脚本目录）
  mkdir -p "${ROOT}/backend/hospital-${m}/src/main/resources/db/migration"
  mkdir -p "${ROOT}/backend/hospital-${m}/src/test/java/${BASE_PKG}/${m}"
done

# 2. 创建前端目录
mkdir -p "${ROOT}/frontend/src/views"
mkdir -p "${ROOT}/frontend/src/api"
mkdir -p "${ROOT}/frontend/src/components"

# 3. 创建文档与部署目录
mkdir -p "${ROOT}/docs/api"

echo "==> 目录结构创建完成："
find "${ROOT}" -type d | sort

echo ""
echo "==> 后续步骤提示："
echo "1. 生成父 pom.xml 与各模块 pom.xml"
echo "2. 生成 application-{dev,test,prod}.yml（密钥用环境变量占位）"
echo "3. 生成 docker-compose.yml（MySQL + Redis + 后端 + Nginx）"
echo "4. 复制 check-layering.py 到 backend 根目录"
echo "5. 初始化 Git 仓库并写入 .gitignore"
