# MySQL 备份与恢复演练手册

## 备份策略

- `db-backup` 每 `BACKUP_INTERVAL_SECONDS`（默认 21600 秒，即 6 小时）执行一次一致性逻辑快照
- 快照使用 `mysqldump --single-transaction`，覆盖表、存储过程、触发器和事件
- 每个 `.sql.gz` 同时生成 `.sha256`，写入后立即执行 `gzip -t`
- 本地 volume 默认保留 7 天，可通过 `BACKUP_RETENTION_DAYS` 调整
- 可选启用 `offsite` profile，使用 rclone 同步至 S3 兼容对象存储

## 校验最新备份

```sh
docker compose exec db-backup sh /scripts/verify-backup.sh
```

## 恢复演练

先恢复到隔离库，禁止默认覆盖生产库：

```sh
docker compose exec db-backup sh /scripts/restore-mysql.sh \
  /backups/hospital_prod-YYYYMMDD-HHMMSS.sql.gz hospital_restore
```

`restore-mysql.sh` 会先校验 gzip 与 SHA-256，再创建 `hospital_restore` 并导入。
只有明确设置 `ALLOW_PROD_RESTORE=true` 时才允许目标库为 `hospital_prod`。

## 演练验收

```sh
docker compose exec -e MYSQL_PWD="$DB_PASSWORD" mysql mysql -uroot hospital_restore \
  -e "SELECT COUNT(*) FROM t_registration; SELECT COUNT(*) FROM t_source; SELECT COUNT(*) FROM t_user;"
```

确认用户、排班、号源、挂号单数量与备份时间点一致后，记录恢复 RTO/RPO 并归档演练结果。
