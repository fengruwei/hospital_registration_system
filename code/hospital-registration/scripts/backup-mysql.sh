#!/bin/sh
set -eu

umask 077
backup_dir="${BACKUP_DIR:-/backups}"
retention_days="${BACKUP_RETENTION_DAYS:-7}"
interval_seconds="${BACKUP_INTERVAL_SECONDS:-21600}"
mkdir -p "$backup_dir"

while true; do
  timestamp=$(date +%Y%m%d-%H%M%S)
  target="$backup_dir/hospital_prod-$timestamp.sql.gz"
  temp="$backup_dir/.hospital_prod-$timestamp.sql"

  if MYSQL_PWD="${DB_PASSWORD}" mysqldump \
      --host="${DB_HOST:-mysql}" \
      --user="${DB_USERNAME:-root}" \
      --single-transaction \
      --routines \
      --triggers \
      --events \
      --set-gtid-purged=OFF \
      hospital_prod > "$temp"; then
    if gzip -c "$temp" > "$target" && gzip -t "$target"; then
      sha256sum "$target" > "$target.sha256"
      find "$backup_dir" -type f -name 'hospital_prod-*.sql.gz' \
        -mtime "+$retention_days" -delete
      find "$backup_dir" -type f -name 'hospital_prod-*.sql.gz.sha256' \
        -mtime "+$retention_days" -delete
      echo "[backup] 完成 $target"
    else
      rm -f "$target"
      echo "[backup] gzip 校验失败" >&2
    fi
  else
    echo "[backup] mysqldump 失败" >&2
  fi
  rm -f "$temp"
  sleep "$interval_seconds"
done
