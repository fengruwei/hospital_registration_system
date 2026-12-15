#!/bin/sh
set -eu

if [ -z "${OFFSITE_BUCKET:-}" ]; then
  echo "[offsite-backup] 未配置 OFFSITE_BUCKET，跳过异地同步"
  exit 0
fi

interval_seconds="${BACKUP_INTERVAL_SECONDS:-21600}"
while true; do
  rclone sync /backups "s3:${OFFSITE_BUCKET}" --checksum --create-empty-src-dirs || \
    echo "[offsite-backup] 本次同步失败，将在下个周期重试" >&2
  sleep "$interval_seconds"
done
