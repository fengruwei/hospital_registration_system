# 文档同步报告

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
