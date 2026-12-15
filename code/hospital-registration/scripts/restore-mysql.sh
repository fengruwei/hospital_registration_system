#!/bin/sh
set -eu

backup_file="${1:?用法: restore-mysql.sh <backup.sql.gz> [target_db]}"
target_db="${2:-hospital_restore}"
db_host="${DB_HOST:-mysql}"
db_user="${DB_USERNAME:-root}"

case "$target_db" in
  *[!A-Za-z0-9_]*)
    echo "目标库名仅允许字母、数字和下划线" >&2
    exit 1
    ;;
esac

if [ "$target_db" = "hospital_prod" ] && [ "${ALLOW_PROD_RESTORE:-false}" != "true" ]; then
  echo "默认禁止直接覆盖 hospital_prod；确认恢复请设置 ALLOW_PROD_RESTORE=true" >&2
  exit 1
fi

gzip -t "$backup_file"
if [ -f "$backup_file.sha256" ]; then
  (cd "$(dirname "$backup_file")" && sha256sum -c "$(basename "$backup_file").sha256")
fi

export MYSQL_PWD="${DB_PASSWORD}"
mysql --host="$db_host" --user="$db_user" \
  -e "CREATE DATABASE IF NOT EXISTS \`$target_db\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
gunzip -c "$backup_file" | mysql --host="$db_host" --user="$db_user" "$target_db"
echo "恢复完成: $backup_file -> $target_db"
