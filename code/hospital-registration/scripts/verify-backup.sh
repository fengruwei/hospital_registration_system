#!/bin/sh
set -eu

backup_dir="${BACKUP_DIR:-/backups}"
latest=$(find "$backup_dir" -maxdepth 1 -type f -name 'hospital_prod-*.sql.gz' \
  -printf '%T@ %p\n' 2>/dev/null | sort -nr | head -n 1 | cut -d' ' -f2-)

if [ -z "$latest" ]; then
  echo "未找到备份文件" >&2
  exit 1
fi

gzip -t "$latest"
if [ -f "$latest.sha256" ]; then
  (cd "$backup_dir" && sha256sum -c "$(basename "$latest").sha256")
fi
echo "备份校验通过: $latest"
