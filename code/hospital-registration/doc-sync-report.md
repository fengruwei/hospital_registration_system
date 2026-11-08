# 文档同步报告

日期：2026-11-08

## 本次代码变更

- 新增管理员科室 CRUD：`/api/admin/depts`
- 新增管理员医生 CRUD：`/api/admin/doctors`
- 新增管理员排班全量查询：`/api/admin/schedules`
- 新增管理员公告草稿、发布、撤回：`/api/admin/messages`
- 新增管理员页面：`frontend/src/views/admin/DeptManage.vue`、`frontend/src/views/admin/DoctorManage.vue`
- 新增管理员页面：`frontend/src/views/admin/ScheduleManage.vue`、`frontend/src/views/admin/MessageManage.vue`
- 新增菜单/路由：`/doctor-manage`、`/message-manage`，仅 `ADMIN` 可访问
- 新增权限控制：`/api/admin/**` 需要 `ROLE_ADMIN`
- 新增数据库表：`t_message_campaign`

## 需要回填的设计文档章节

| 章节 | 需要更新的内容 |
|------|----------------|
| 1.3 功能需求清单 | FR-07、FR-08 已有定义，无需修改 |
| 3.5 关键接口定义 | 补充科室、医生、排班查询、公告草稿/发布/撤回接口 |
| 5.2 源码目录结构 | 补充管理员 Controller、ApplicationService、Repository 实现 |
| 5.3 前端页面/路由 | 补充“医生管理”“公告管理”菜单与对应路由 |
| 6.10 安全运行机制 | 说明 `/api/admin/**` 由 JWT 角色 `ADMIN` 保护 |

## 当前接口契约

完整契约见 `docs/api/openapi.yaml`。
