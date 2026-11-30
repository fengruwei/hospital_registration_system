#!/bin/sh
set -eu

umask 077
backup_dir=/backups
retention_days="${BACKUP_RETENTION_DAYS:-7}"
mkdir -p "$backup_dir"

while true; do
  timestamp=$(date +%Y%m%d-%H%M%S)
  target="$backup_dir/hospital_prod-$timestamp.sql.gz"
  temp="$backup_dir/.hospital_prod-$timestamp.sql"

  if mysqldump \
      --host=mysql \
      --user="${DB_USERNAME:-root}" \
      --password="${DB_PASSWORD}" \
      --single-transaction \
      --routines \
      --triggers \
      --events \
      --set-gtid-purged=OFF \
      hospital_prod > "$temp"; then
    gzip -c "$temp" > "$target"
    find "$backup_dir" -type f -name 'hospital_prod-*.sql.gz' \
      -mtime "+$retention_days" -delete
  fi
  rm -f "$temp"

  sleep 86400
done
