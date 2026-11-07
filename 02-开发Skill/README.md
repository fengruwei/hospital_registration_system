# 开发用 AI Skill 包说明

> 医院挂号管理系统 · 项目专属 AI Skill 包
> 用途：把本项目的架构约束编码成可复用的 Skill，让 AI 生成代码/文档时自动遵守分层、命名、依赖规范。

## Skill 清单

| Skill | 目录 | 触发场景 | 可执行资产 |
|-------|------|---------|-----------|
| project-scaffold | `project-scaffold/` | 初始化项目/搭建骨架 | `scripts/init-project.sh` |
| module-generator | `module-generator/` | 新增业务模块/接口 | `templates/`（4 层 Java 模板）+ `scripts/check-layering.py` |
| arch-doc-sync | `arch-doc-sync/` | 代码→文档反向同步 | `scripts/scan-structure.py` + `scripts/scan-tables.py` |

## 与架构约束的对应关系

| Skill 中的强制约束 | 对应开发视图规范 | 对应 ADR |
|------------------|----------------|---------|
| 四层单向依赖（controller→application→domain←infrastructure） | V2 目录结构 | ADR-008 |
| 禁止 domain 层引入框架注解 | V7 编码规范 | ADR-008 |
| 统一返回 Result<T> + BizException | V7 异常规范 | — |
| @Transactional 仅在 application 层 | V7 事务规范 | ADR-003 |
| 金额 BigDecimal、时间 LocalDateTime | V7 编码规范 | — |
| 状态用枚举、禁止魔法数字 | V7 编码规范 | ADR-009 |
| 密钥不落库、敏感字段脱敏 | V5 密钥管理 | ADR-005 |

> 以上约束与《架构设计说明书》开发视图 V2/V7 完全一致，逐条可核对。

## 使用证据

- 使用记录见 `usage-log.md`（要求 ≥5 次，含"AI 生成了什么 / 我改了什么 / 为什么"的反思）
- 评分对照：数量与规范（2 分）+ 一致性（2 分）+ 可执行资产（2 分）+ 实效与反思（2 分）
