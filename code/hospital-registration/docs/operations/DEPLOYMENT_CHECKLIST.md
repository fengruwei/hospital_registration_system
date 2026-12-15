# 部署与验收清单

## 1. 部署前检查

- Docker Engine 24+、Docker Compose v2
- 服务器建议 2 核 4GB，磁盘 50GB
- 安全组仅开放 22（白名单）、80、443
- 准备 `.env`，至少配置强随机 `DB_PASSWORD` 与不少于 32 字节的 `JWT_SECRET`
- 不提交 `.env`；使用 `.env.example` 作为字段模板

## 2. 部署命令

```sh
cp .env.example .env
# 编辑 .env
sh scripts/deploy.sh
sh scripts/smoke-test.sh
```

`deploy.sh` 会执行 `docker compose config -q`、重建并启动服务，并等待 Nginx `/health` 就绪。

## 3. 必验项目

1. `docker compose ps`：MySQL、Redis、后端、Nginx、备份服务为 healthy/running
2. 公网或本机访问 `http://<host>/` 与 `https://<host>/`（当前默认自签证书）
3. 访问 `http://<host>/swagger-ui.html` 能打开接口文档
4. 登录患者、医生、管理员三个账号并验证菜单与角色权限
5. 无 Bearer Token 访问受保护接口返回 401；越权访问返回 403
6. 写请求缺少 `X-Request-Nonce` 返回 400，重复 nonce 返回 409
7. 创建挂号缺少 `Idempotency-Key` 返回 400；相同键重放不产生第二张挂号单
8. 支付成功后号源状态为 `OCCUPIED(2)`；取消已支付挂号后支付单为 `REFUNDED(4)` 且号源恢复 `AVAILABLE(0)`
9. 超时关单后支付单为 `CLOSED(3)`、号源恢复 `AVAILABLE(0)` 并产生站内通知
10. `/actuator/prometheus` 从公网经 Nginx 返回 403，容器网络内 Prometheus 可抓取
11. `docker compose exec db-backup sh /scripts/verify-backup.sh` 校验最新备份通过
12. `docker compose exec mysql mysql ...` 查询 `flyway_schema_history` 最新版本为 V10

## 4. 云服务器部署与证据

在云服务器克隆仓库后进入 `code/hospital-registration`，执行：

```sh
sh scripts/deploy.sh
BASE_URL=http://127.0.0.1 sh scripts/smoke-test.sh
docker compose ps > deploy-evidence-ps.txt
curl -fsS http://127.0.0.1/actuator/health > deploy-evidence-health.json
```

截图或文件保存位置建议统一放入 `screenshots/cloud-deploy/`：

- 公网 HTTP/HTTPS 首页
- 三类角色登录后的首页
- `docker compose ps`
- 健康检查与冒烟测试输出
- Swagger 页面
- 备份文件名及校验结果

> 真实云服务器地址和凭据由部署者提供；没有服务器 SSH 凭据时只能在本地 Compose 完成同构部署验收。

## 5. 监控与异地备份（可选）

```sh
docker compose -f docker-compose.yml \
  -f monitoring/docker-compose.monitoring.yml \
  --profile monitoring up -d

docker compose --profile offsite up -d
```

监控 UI 仅绑定 `127.0.0.1:9090` 与 `127.0.0.1:9093`，不对外网开放。
