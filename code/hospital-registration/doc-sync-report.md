# 文档同步报告

日期：2026-11-03

## 本次代码变更

- 新增管理员科室 CRUD：`/api/admin/depts`
- 新增管理员医生 CRUD：`/api/admin/doctors`
- 新增管理员页面：`frontend/src/views/admin/DeptManage.vue`、`frontend/src/views/admin/DoctorManage.vue`
- 新增菜单/路由：`/doctor-manage`，仅 `ADMIN` 可访问
- 新增权限控制：`/api/admin/**` 需要 `ROLE_ADMIN`

## 需要回填的设计文档章节

| 章节 | 需要更新的内容 |
|------|----------------|
| 1.3 功能需求清单 | FR-07、FR-08 已有定义，无需修改 |
| 3.5 关键接口定义 | 补充科室新增/修改/停用、医生新增/修改/停用接口 |
| 5.2 源码目录结构 | 补充 `AdminMasterDataController`、`DeptAdminApplicationService`、`DoctorAdminApplicationService` |
| 5.3 前端页面/路由 | 补充“医生管理”菜单与 `/doctor-manage` 路由 |
| 6.10 安全运行机制 | 说明 `/api/admin/**` 由 JWT 角色 `ADMIN` 保护 |

## 当前接口契约

完整契约见 `docs/api/openapi.yaml`。
