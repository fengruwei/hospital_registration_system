# 文档同步报告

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
