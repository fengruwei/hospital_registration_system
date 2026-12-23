# 文档同步报告

日期：2026-12-23

## 上线前交付项补齐：契约、可观测性、告警、备份与发布流水线

### 本次代码与配置变更

- 文档口径：`00-项目整体方案.md` 的 FR-22 改为“就诊记录保存”；`01-竞品分析报告.md`、`03-核心架构图.md`、`08-架构设计说明书-第6章.md` 移除未实现的“扣诚信分/诚信约束”，统一为标记爽约和爽约记录
- 前端补齐：`MyRegistration.vue` 增加“停诊取消(5)/爽约(6)”筛选项；`Message.vue` 增加“支付超时通知(5)/退款通知(6)”类型与标签
- OpenAPI：静态契约从 39 个操作补全到 54 个操作，与全部 Controller 接口一一对应，新增登录/注册/个人信息、挂号支付/取消/查询/分页、排班列表/停诊、基础数据、消息、就诊分页和统计看板模型
- 异步链路：`AsyncConfig` 新增 MDC `TaskDecorator`，将请求线程的 `traceId/spanId` 透传到消息事件线程池并在任务结束后恢复上下文
- 限流安全：Nginx 以 `$remote_addr` 覆写 `X-Forwarded-For`，`ApiRateLimitFilter` 优先采用网关写入的 `X-Real-IP`，防止客户端伪造代理头绕过限流
- 告警外发：`alertmanager-entrypoint.sh` 根据 `ALERT_WEBHOOK_URL` 渲染 Webhook 配置，未配置时保留默认 noop 接收器；Compose 挂载脚本和模板
- 异地备份：`offsite-backup.sh` 支持 `OFFSITE_REMOTE` 和 `OFFSITE_RUN_ONCE`，可通过 `docker compose --profile offsite run` 做单次同步校验；Compose 增加 S3 path-style 开关
- CD 与安全扫描：新增 `.github/workflows/deploy.yml`（仅 `main` 手动触发、GitHub Environment、required secrets 校验、SSH 发布和冒烟）；Maven 增加 `security` profile，新增 `.github/workflows/security.yml` 每周/手动执行 OWASP dependency-check
- 测试补强：新增 `AsyncConfigTest`、`ScheduledTasksTest`、限流伪造头测试；Playwright E2E 从 4 条扩展到 7 条，覆盖已支付取消退款通知、停诊通知/筛选、统计看板
- 运维文档：同步 `README.md`、`07-架构设计说明书-第5章.md`、`08-架构设计说明书-第6章.md`、部署/监控/恢复手册

### 校验结果

- `mvn verify`：9 个模块构建成功，共 140 个测试，134 个执行成功、0 失败，6 个 Testcontainers 用例因构建容器未挂载 Docker Socket 跳过；JaCoCo 核心层 60% 门禁全部通过
- Testcontainers 真实执行（Docker Socket + `host.docker.internal` + API `1.44`）：6 个用例全部通过、0 跳过，Spring 上下文成功加载新增 `TaskDecorator` Bean
- 前端 `npm run build` 通过；Playwright 本地 Edge 运行 7 条 E2E 全部通过（原 4 条 + 退款通知、停诊筛选、统计看板）
- OpenAPI 契约核对：Controller 54 个操作，OpenAPI 54 个操作，缺失 0、多余 0；OpenAPI 与 4 个 GitHub Actions YAML 解析通过
- 告警配置：Alertmanager 在 Webhook 模式和默认模式下 `amtool check-config` 均为 SUCCESS；Compose monitoring profile 下 Prometheus 抓取 `backend` 为 `up`，Alertmanager ready=200，Nginx 访问 `/actuator/prometheus` 返回 403，后端指标含 1656 条 `http_server_requests_seconds_bucket` 序列
- 备份恢复：新快照 `hospital_prod-20261223-184150.sql.gz` 通过 gzip/SHA-256 校验；恢复到 `hospital_restore` 耗时 1.15 秒，得到 19 张表（18 张业务表 + Flyway 历史表），最新迁移为 V10，验收后已删除临时库
- 异地备份：使用 rclone `local` 远端和现有备份卷验证单次同步成功，`.sql.gz` 与 `.sha256` 均被同步；S3 环境变量通过 `rclone config show s3` 验证可识别
- 冒烟与容器：`docker compose up -d --build` 后主栈健康，`nginx -t` 通过，`scripts/smoke-test.sh` 通过；E2E 临时用户、排班、挂号、支付、消息和 Redis 缓存已清理
- 安全扫描：Maven `security` profile 与 `dependency-check-maven 13.1.0` 已成功解析并启动 NVD 数据同步；无 `NVD_API_KEY` 时首轮需拉取约 45.3 万条 CVE，本次未等待全量下载完成，CI 工作流已预留 `NVD_API_KEY` secret
- `check-layering.py` 检查 167 个 Java 文件通过；`git diff --check` 通过

### 剩余外部阻塞

- 云服务器真实公网部署仍缺少 SSH、域名和安全组凭据；本地已交付可手动触发的 `Deploy` 工作流和 `DEPLOYMENT_CHECKLIST.md`
- 真实告警 Webhook 与 S3 对象存储凭据由部署者提供；当前已完成无凭据兼容模式和本地链路验证
- 完整 NVD 首轮下载和后续每周扫描需在 GitHub Actions 配置 `NVD_API_KEY` 后执行

---

日期：2026-12-15

## 状态闭环、预约幂等、RBAC 权限码与运行韧性补齐

### 本次代码与配置变更

- 状态闭环：支付成功将号源从 `LOCKED(1)` 迁为 `OCCUPIED(2)`；超时关单关闭支付单、释放号源并发布超时事件；患者取消和停诊取消按支付状态关闭或模拟退款，支付单新增 `CLOSED(3)`、`REFUNDED(4)` 与 `refund_time`
- 预约一致性：创建挂号要求 16-64 位 `Idempotency-Key`；同一患者同一排班存在待支付/待就诊/已报到预约时拒绝重复；V8 增加幂等唯一键和活动预约生成列唯一键；订单号升级为 32 位
- RBAC 与配置安全：接口按“角色 + 权限码”双重鉴权，新增 `payment:callback` 权限；移除基础/生产配置及 Compose 默认 JWT/数据库密码；补齐注册、排班、号源、金额和归属校验
- 缓存与补偿：排班列表、号源余量、可用号源增加 Redis 缓存和 TTL 抖动；锁号前读具体号源并 `FOR UPDATE SKIP LOCKED`；通知改为提交后异步执行，失败落 `t_message_delivery_failure` 并定时补偿，最多重试 3 次
- 可观测与运维：增加 `traceId`/`spanId`、Prometheus 直方图、5 条告警规则、6 小时 MySQL 一致性备份、SHA-256 校验、隔离库恢复、异地备份脚本、GitHub Actions CI/压测工作流、Playwright E2E 和部署检查清单
- 文档同步脚本：`scan-tables.py` 跳过构建产物并去重，预期表数更新为 18

### 结构与数据扫描

- `scan-structure.py`：19 个 Controller，模块四层结构未变化
- `scan-tables.py`：去重后 18 张业务表，Flyway 迁移 V1-V10，与数据字典一致
- `check-layering.py`：检查 167 个 main Java 文件，架构约束通过

### 校验结果

- `mvn verify`：全部 9 个模块构建成功；134 个测试中 128 个执行成功、0 失败，6 个 Testcontainers 用例因构建容器未挂载 Docker Socket 跳过；JaCoCo 核心 application/domain-service 层 60% 行覆盖门禁全部通过（为 `hospital-visit` 新增 3 个应用服务测试）
- Testcontainers 真实执行（Docker Socket + `host.docker.internal` + `TESTCONTAINERS_RYUK_DISABLED=true` + API `1.44`）：6 个用例全部通过、0 跳过，覆盖 100 并发抢 1/5 号源、同一患者并发防重、支付占用与取消退款、401/403、权限码缺失 403
- `npm run build`：前端构建通过；Playwright 本地 Edge 运行 4 条 E2E 全部通过（管理员 RBAC/系统参数、医生接诊、忘记密码两步、患者挂号并取消）
- 备份恢复：新快照 `hospital_prod-20261215-140527.sql.gz` 通过 gzip/SHA-256 校验，恢复到 `hospital_restore` 后为 19 张表（18 张业务表 + Flyway 历史表）且最新迁移为 V10，验收后已删除临时库
- 监控验收：Prometheus 抓取 `backend:8080/actuator/prometheus` 为 `up`，加载 5 条告警规则，Alertmanager 就绪；经 Nginx 访问 `/actuator/prometheus` 返回 403，后端指标包含 `http_server_requests_seconds_bucket`
- `scripts/smoke-test.sh`：health、SPA、登录、个人信息、幂等头 400、首次写请求 200、重复 nonce 409 全部通过
- Docker Compose 与 YAML：基础配置、monitoring overlay、OpenAPI、GitHub Actions 配置解析通过；`git diff --check` 通过
- k6 最新基线（80 iter/s × 20s）：NFR-01 预约提交 1601 次、业务成功率 100%、HTTP 失败率 0%、P95 `60.13ms`、P99 `110.78ms`；NFR-02 排班列表 P95 `6.12ms`、号源余量 P95 `6.55ms`，业务成功率 100%，压测临时数据已清理

### 剩余风险与未执行项

- 尚未获得云服务器 SSH、域名和安全组凭据，真实公网部署与公网验收待提供访问方式后执行；本地 Compose 同构部署已通过
- Alertmanager 当前仅保留告警，生产环境需配置邮件/Webhook 接收器；异地备份需提供 S3 兼容存储凭据
- 支付与退款、短信验证码仍为课程演示用 Mock，不代表已接入真实支付或短信服务
- 本地 Windows Docker Desktop 运行 Testcontainers 时需显式挂载 Docker Socket、设置 `host.docker.internal`、禁用 Ryuk 并兼容 Docker API 版本

---

日期：2026-12-14

## FR-22 口径、密码重置 Mock、JWT 防重放与 NFR 压测补齐

### 本次代码与配置变更

- FR-22 统一为“就诊记录保存”：医生端反馈、接口说明和审计日志动作改为“保存/就诊已完成”，保留未来冷热分离预留，不实现历史归档
- 密码重置：新增 `PasswordResetCodeSender` 领域端口和 `MockSmsPasswordResetCodeSender` 适配器；前端新增 `/forgot-password` 两步重置页面及登录页“忘记密码”入口
- 并发一致性：100 个并发请求抢 1 个号源、100 个并发请求抢 5 个号源，断言仅成功 1/5 个、挂号数=占用号源数=总号源数、剩余可用号源为 0
- NFR-01/NFR-02：新增 k6 预约提交与号源查询脚本，补充业务成功率指标和实测报告
- JWT：有效期改为 `7200` 秒（`JWT_EXPIRE_SECONDS`），Token 增加 `jti` 与 token `nonce`；认证后的写请求校验唯一 `X-Request-Nonce`，Redis 5 分钟去重并在 Redis 故障时降级到本地缓存
- 敏感字段：手机号/身份证号只保存脱敏值，并另存 SHA-256 不可逆索引（Flyway V7）；`/api/auth/me` 不返回哈希索引，医生编辑资料留空手机号时不覆盖原值

### 结构与数据扫描

- `scan-structure.py`：识别 19 个 Controller，模块目录结构未变化
- `scan-tables.py`：源码迁移脚本去重后仍为 17 张业务表；`V7__mask_and_hash_sensitive_fields.sql` 仅新增 `phone_hash`、`id_card_hash` 及索引，不新增表

### 已同步文档

- `03-核心架构图.md`、`05-架构设计说明书-第1-2章.md`、`06-架构设计说明书-第3-4章.md`、`08-架构设计说明书-第6章.md`：FR-22 口径统一为就诊记录保存
- `04-数据模型与ER图.md`：补充 `phone_hash`、`id_card_hash` 字段及不可逆索引说明
- `06-架构设计说明书-第3-4章.md`、`08-架构设计说明书-第6章.md`：同步敏感字段脱敏存储、JWT `jti/nonce` 与 `X-Request-Nonce` 防重放
- `docs/api/openapi.yaml`：同步 JWT 2 小时、写请求 nonce 约束和服务地址 `http://localhost`
- `perf/PERFORMANCE_REPORT.md`：新增 NFR-01/NFR-02 实测 P95、P99、QPS、错误率和环境说明

### 校验结果

- `mvn -o verify`：93 个测试用例中 90 个执行成功、0 失败、3 个 Testcontainers 用例因宿主机 Windows Docker 管道/API 版本兼容问题跳过；打包成功
- Testcontainers 真实执行（Maven 容器 + Docker socket + `-Dapi.version=1.44`）：3 个用例全部执行成功、0 跳过、0 失败；包含 100 并发抢 1 个号源、100 并发抢 5 个号源、匿名 401/越权 403
- `npm run build`：通过
- `check-layering.py`：检查 161 个 main Java 文件并通过
- `git diff --check`：通过
- Docker Compose 重建并通过：仅 Nginx 发布 80/443，V7 已迁移至 `hospital_prod` v7，5 个服务最终健康，容器内 HTTP/HTTPS health 返回 200，`/forgot-password` SPA 路由返回 200，`X-Trace-Id` 透传正常
- 真实接口冒烟：JWT 有效期 7200 秒且含 `jti/nonce`；写请求缺少 nonce 返回 400，首次 nonce 正常进入业务，重复 nonce 返回 409；临时用户注册后手机号/身份证脱敏且 SHA-256 索引匹配，Mock 短信日志含脱敏手机号和 6 位验证码，重置后旧密码 401、新密码登录成功，临时数据已清理
- k6 实测：NFR-01 预约提交 80 iter/s × 20s，业务成功率 100%，HTTP 失败率 0%，P95 `79.09ms`；NFR-02 号源查询排班列表 P95 `12.19ms`、号源余量 P95 `14.85ms`，业务成功率 100%，HTTP 失败率 0%

### 剩余风险

- Mock 短信适配器会在后端日志输出验证码，仅适用于课程演示；生产环境需替换为真实短信服务并禁止记录明文验证码
- SHA-256 是不可逆摘要，但手机号/身份证号属于低熵字段；生产环境建议改为带服务端密钥的 HMAC 盲索引或字段加密方案
- Testcontainers 1.21.3 默认使用旧 Docker API，Docker Engine 29 下需传 `-Dapi.version=1.44`；后续 CI/CD 应显式配置或升级 Testcontainers
- NFR 数据来自本地单实例 80 RPS/接口基线压测，不代表生产容量

---

日期：2026-11-30

## P1 架构与运行韧性补齐

### 本次变更

- Compose 新增前端多阶段构建和 Nginx HTTP/HTTPS 服务，只发布 80/443
- MySQL 3306 和后端 8080 改为容器网络内部端口，不再映射宿主机
- 新增 MySQL 每日备份服务、gzip 压缩和保留天数清理
- 号源锁 Redis 故障时冷却 30 秒并回退 MySQL 行锁
- 新增 Redis 固定窗口限流，Redis 故障时回退本地固定窗口
- 新增 `X-Trace-Id` 透传、MDC 日志字段和响应头
- 新增 Actuator `health/info/metrics/prometheus`
- 分层脚本改为递归识别所有层子目录，并排除测试源码
- domain 实体移除 MyBatis 注解，使用全局 `t_` 表前缀；状态更新改为显式 version 条件
- application/controller 直连 mapper 改为 domain repository 端口

### 验证结果

- Docker Compose 配置解析通过，发布端口仅为 `nginx:80/443`
- `mvn verify`：通过，84 个测试中 82 个执行成功、0 失败，2 个 Testcontainers 用例跳过
- Nginx 镜像构建、`nginx -t`、HTTP/HTTPS health 和 API 反向代理通过
- 后端镜像构建通过
- MySQL 备份实际生成 `hospital_prod-*.sql.gz`，`gzip -t` 通过
- 最新 JAR 容器启动通过：Actuator health 200、Prometheus 200、traceId 响应头透传、限流实际返回 429
- `check-layering.py` 递归检查 158 个 main Java 文件并通过

### 剩余风险

- 当前 443 使用容器启动时生成的自签证书，生产环境应挂载正式证书
- 备份卷为本地 Docker volume，生产环境仍需同步到对象存储或异地备份
- Testcontainers 并发测试仍受当前 Docker Java 客户端兼容性影响而跳过

---

日期：2026-11-30

## P1 明确缺失功能补齐

### 本次代码变更

- FR-03：新增角色列表、权限列表、用户列表、用户角色分配、角色权限分配接口和管理员 RBAC 页面
- FR-12：新增 `/api/schedule/{scheduleId}/availability` 和 `/api/schedule/{scheduleId}/sources`，挂号大厅展示真实可用余量
- FR-04：新增 Redis 一次性验证码密码重置接口，验证码 5 分钟有效并通过原子读取删除保证一次性
- FR-25：新增管理员 `/api/payment/callback`，支持 `SUCCESS/FAILED`，分别发布支付成功和失败事件
- FR-22：不实现历史归档；医生端提示由“已归档”改为“已保存，就诊已完成”

### 结构与数据扫描

- 新增 Controller：`AdminRbacController`、`PasswordResetController`、`PaymentController`
- 未新增数据库表，仍为 17 张唯一业务表
- 密码重置验证码存放 Redis Key：`auth:password-reset:{username}`

### 已同步文档

- `06-架构设计说明书-第3-4章.md`：更新 IF-02、IF-03、IF-08、IF-13 和 FR-22 语义
- `05-架构设计说明书-第1-2章.md`：FR-22 明确为“就诊记录保存（归档能力预留）”
- `08-架构设计说明书-第6章.md`：补充支付失败事件
- `10-架构设计说明书-第8章.md`：更新 FR-03 逻辑单元
- `11-架构设计说明书-附录BCD.md`：更新号源锁、支付回调、RBAC 和密码重置代码索引
- `docs/api/openapi.yaml`：新增 RBAC、号源余量、密码重置和支付回调契约

### 校验结果

- `mvn verify`：通过，81 个测试中 79 个执行成功、0 失败，2 个 Testcontainers 用例因当前 Docker Java 客户端兼容问题跳过
- `npm run build`：通过
- OpenAPI YAML：解析通过
- `check-layering.py`：通过
- 最新 JAR 已挂载到临时 Docker 容器并完成真实接口冒烟：RBAC 列表/关系、用户角色与角色权限原值回写、号源余量和详情、密码重置 Redis TTL、支付回调权限与 404 路由均正常

### 剩余风险

- 项目未接入短信或邮件服务，密码重置验证码已写入 Redis，但“发送”仍为课程项目中的模拟环节
- 支付回调仅管理员可调用，用于模拟网关；生产接入时需替换为签名校验的服务端回调

---

日期：2026-11-30

## 本次代码变更

- 患者注册事务内绑定 `PATIENT` 角色
- 接口安全策略改为“除登录、注册、Swagger 和错误页外全部需要认证”，并按患者、医生、管理员配置接口权限
- 支付、取消、按订单号查询增加当前用户归属校验
- 号源锁改为 Redis 原子扣减 + MySQL `SELECT ... FOR UPDATE SKIP LOCKED` 获取具体号源 ID + 按 ID 条件更新
- domain 层新增 `SourceLockRepository` 接口，Redis/MyBatis 实现下沉到 infrastructure
- 所有 `updateById` 调用检查影响行数，冲突时抛出 409 业务异常
- 新增 1 个注册角色单测、3 个挂号归属/乐观锁单测、1 个 Testcontainers 并发集成测试类

## 结构与数据扫描

- `scan-structure.py`：识别 16 个 Controller，模块目录结构未变化
- `scan-tables.py`：17 张唯一业务表，未新增表；扫描脚本输出 34 行是因为每个迁移目录被重复扫描一次
- 领域模型、ER 图和数据字典关系未变化，本次不新增 Flyway 迁移

## 已同步文档

- `06-架构设计说明书-第3-4章.md`：同步具体号源行锁、缓存 Key 和 TTL、事务回滚补偿
- `08-架构设计说明书-第6章.md`：同步并发控制、阻塞边界和 Redis 故障策略
- `10-架构设计说明书-第8章.md`：同步 FR-17 实现机制和五视图追溯描述
- `docs/api/openapi.yaml`：补充全局认证要求、角色权限和订单归属校验说明

## 校验结果

- `mvn verify`：通过，63 个单元测试执行成功，0 失败，打包成功
- Testcontainers 1.21.3：2 个集成测试编译通过；已尝试 Docker Desktop `desktop-linux` 管道，但 Java Docker 客户端调用引擎信息接口返回 400，运行阶段跳过
- `check-layering.py`：通过
- `git diff --check`：通过
- 前端未修改，无需重新构建

## 剩余风险

- Testcontainers 并发测试需要在 Docker Java 客户端兼容的环境中执行后才能形成最终并发验收证据
- `check-layering.py` 仍只检查目录名恰好为 `domain` 的路径，对 `domain/service` 等子目录存在漏检
- 项目既有领域实体仍包含 MyBatis 注解，本次仅保证新增的号源锁领域接口和服务不依赖框架

---

日期：2026-11-13

## 本次代码变更

- 新增当前用户个人信息查询、修改与密码修改：`GET/PUT /api/profile`、`PUT /api/profile/password`
- 新增管理员系统参数分页查询与修改：`GET /api/admin/system-configs`、`PUT /api/admin/system-configs/{configKey}`
- 新增管理员操作日志分页查询：`GET /api/admin/operation-logs`
- 新增管理员排班修改：`PUT /api/admin/schedules/{id}`
- 报到调整为医生端操作，并在后端校验医生归属：`POST /api/registration/checkin/{id}`
- 新增操作审计注解与 AOP，覆盖个人信息、密码、科室、医生、排班、公告、系统参数、报到和完成就诊
- 新增 Flyway 迁移：`V4__profile_config_audit.sql`
- 新增前端页面：`ProfileDialog.vue`、`SystemConfig.vue`、`OperationLog.vue`
- 新增管理员路由：`/system-config`、`/operation-log`
- 排班管理增加“编辑”；患者端移除报到；医生接诊页增加报到

## 数据表变化

`scan-tables.py` 扫描源迁移脚本得到 17 张业务表：

- 原有业务表 14 张
- `t_message_campaign`
- `t_system_config`
- `t_operation_log`

## 已同步文档

- `04-数据模型与ER图.md`：ER 实体、核心实体说明和逐字段数据字典更新为 17 张表
- `05-架构设计说明书-第1-2章.md`：FR-10 权限调整为管理员，FR-15 报到权限调整为医生
- `06-架构设计说明书-第3-4章.md`：关键接口扩展至 12 个，数据字典更新为 17 张表
- `07-架构设计说明书-第5章.md`：同步 auth/app 职责、本地端口 18080 与前端代理
- `10-架构设计说明书-第8章.md`：追溯矩阵扩展至 16 条核心需求
- `11-架构设计说明书-附录BCD.md`：补充个人信息、系统参数、操作审计、排班修改实现位置
- `docs/api/openapi.yaml`：先于代码补充个人信息、系统参数、操作日志、排班修改和医生报到契约

## 校验结果

- `mvn verify`：通过（46 个测试，0 失败）
- `npm run build`：通过
- Flyway：`hospital_prod` 已成功迁移至 V4
- `scan-tables.py`：源代码迁移脚本共 17 张业务表
- `check-layering.py`：逐模块执行通过
- Docker：`hospital-backend` 在 `18080` 启动并通过接口联调

## 剩余风险

- 现有种子数据中的部分医生姓名存在历史编码异常，不属于本次功能改动。
- `V4` 中 MySQL `ON DUPLICATE KEY UPDATE VALUES()` 在 MySQL 8 会给出弃用警告，但迁移已成功执行；为保持 Flyway 校验和稳定，不修改已应用脚本。
