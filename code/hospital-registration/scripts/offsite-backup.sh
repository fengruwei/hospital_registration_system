#!/bin/sh
set -eu

if [ -z "${OFFSITE_BUCKET:-}" ]; then
  echo "[offsite-backup] 未配置 OFFSITE_BUCKET，跳过异地同步"
  exit 0
fi

remote="${OFFSITE_REMOTE:-s3}"
run_once="${OFFSITE_RUN_ONCE:-false}"
interval_seconds="${BACKUP_INTERVAL_SECONDS:-21600}"
while true; do
  if rclone sync /backups "${remote}:${OFFSITE_BUCKET}" \
      --checksum --create-empty-src-dirs; then
    echo "[offsite-backup] 同步完成 ${remote}:${OFFSITE_BUCKET}"
    if [ "$run_once" = "true" ]; then
      exit 0
    fi
  else
    echo "[offsite-backup] 本次同步失败，将在下个周期重试" >&2
    if [ "$run_once" = "true" ]; then
      exit 1
    fi
  fi
  sleep "$interval_seconds"
done
