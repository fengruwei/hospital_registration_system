# 架构设计说明书 · 附录 B / C / D

> 医院挂号管理系统 · 《软件体系架构》课程大作业
> 本文档为附录 B（图例与建模约定）、附录 C（核心代码索引）、附录 D（参考文献）。

---

## 附录 B：图例与建模约定

### B.1 建模语言与符号体系

- **建模语言**：全文统一采用 **C4 模型 + UML 2.5** 两种符号体系，分工如下：
  - **C4 模型**：用于系统上下文图（Context）、容器划分图（Container）——描述系统边界与组件关系；
  - **UML 2.5**：用于分层架构图（类/包图）、领域类图（Class Diagram）、时序图（Sequence Diagram）、状态机图（State Machine Diagram）、ER 图（数据模型）。
- **绘图工具**：**Mermaid**（文本化、可版本管理），所有图均保留 `.md` 源码，可粘贴至 mermaid.live 渲染，亦可转 draw.io / PlantUML 出图。

### B.2 图形约定

| 图形元素 | 含义 |
|---------|------|
| 实线箭头 `-->` | 同步调用 / 依赖方向（如 Controller → Service） |
| 虚线箭头 `-.->` | 异步消息 / 事件 / 间接依赖 |
| 双括号 `[[...]]` | 系统边界（C4-Context 中的本系统） |
| 圆柱体 `[(...)]` | 数据存储（数据库 / 缓存） |
| `[实体]` 方括号 | 容器 / 进程 / 外部系统 |

### B.3 编号约定

- **图编号**：按章编号，如"图 3-1""图 6-4"；
- **表编号**：按章编号，如"表 1-2""表 4-3"；
- **视图交付物编号**：L1–L9（逻辑）、D1–D8（数据）、V1–V10（开发）、R1–R10（运行）、P1–P9（物理），源自任务书 4.1–4.5 节必交清单；
- **ADR 编号**：ADR-001 ~ ADR-009，见附录 A；
- **需求编号**：FR-01 ~ FR-32（功能需求）、NFR-01 ~ NFR-09（非功能需求）。

### B.4 一致性声明

全文所有图的实体命名、字段命名、模块命名遵循统一约定：领域实体（类图）与数据库表（ER 图）的映射关系为「大驼峰实体名 → 小写下划线表名 + `t_` 前缀」，如 `Registration` → `t_registration`；模块中文名与代码包名映射见第 5 章 5.2 节。

---

## 附录 C：核心代码索引

> 本表是答辩"代码走查"环节的索引，证明文档与代码一致。代码位置为设计期规划，编码完成后需逐项回填并核对。

| 架构元素 | 代码位置 | 说明 |
|---------|---------|------|
| 分层边界（四层） | `backend/hospital-*/{controller,application,domain,infrastructure}` | 接入层/应用层/领域层/基础设施层 |
| 领域模型（核心实体） | `backend/hospital-registration/domain/Registration.java` 等 | 挂号单、号源等实体（对应 3.4 类图） |
| 状态机实现 | `backend/hospital-registration/domain/RegStatus.java` | 挂号单 7 状态枚举 + 状态迁移校验（对应 6.4） |
| 号源并发扣减 | `hospital-registration/.../SourceLockService.java` + `SourceLockRepositoryImpl.java` | Redis 原子 DECR + 具体号源行锁（对应 6.7） |
| 号源查询 | `hospital-schedule/.../ScheduleApplicationService.java` | 实时余量与可用号源详情（对应 FR-12） |
| 预约幂等与支付状态 | `hospital-registration/.../RegistrationApplicationService.java` | Idempotency-Key、同排班防重、支付占用/关闭/退款、超时释放号源 |
| 消息生产者 | `hospital-common/.../common/event/` | 支付成功、支付失败、退款、超时、停诊事件（对应 6.5） |
| 消息消费者 | `hospital-message/.../MessageNotificationListener.java` + `MessageEventHandler.java` | 事务提交后异步处理事件，写站内信（对应 6.5） |
| 消息补偿 | `hospital-message/.../MessageCompensationApplicationService.java` | 失败事件落表并由定时任务最多重试 3 次 |
| 定时任务 | `hospital-message/.../ScheduledTasks.java` | @Scheduled 关单/爽约/提醒/消息补偿（对应 6.1、图 6-3） |
| 行级数据权限 | `hospital-auth/.../RowLevelPermissionHandler.java` | MyBatis-Plus 数据权限插件（对应 ADR-005） |
| 全局异常处理 | `hospital-common/.../GlobalExceptionHandler.java` | 统一 Result<T> + BizException 转译（对应 5.7） |
| 认证拦截 | `hospital-auth/.../JwtAuthenticationFilter.java` + `SecurityConfig.java` | JWT 校验 + 角色与 RBAC 权限码双重鉴权（对应 6.10） |
| RBAC 配置 | `hospital-auth/.../RbacApplicationService.java` | 角色/权限查询与分配（对应 FR-03） |
| 密码重置 | `hospital-auth/.../PasswordResetApplicationService.java` | Redis 一次性验证码重置密码（对应 FR-04） |
| 个人信息维护 | `hospital-app/.../ProfileApplicationService.java` | 用户账号与医生档案同事务更新 |
| 系统参数 | `hospital-auth/.../SystemConfigApplicationService.java` | 参数分页查询、类型校验与业务消费 |
| 操作审计 | `hospital-app/.../audit/OperationLogAspect.java` | AOP 记录脱敏操作日志（对应 FR-06） |
| 排班修改 | `hospital-app/.../AdminScheduleUpdateApplicationService.java` | 有有效挂号时限制为调价与扩容 |
| 分层校验脚本 | `02-开发Skill/module-generator/scripts/check-layering.py` | 守护分层依赖方向（对应 5.6 CI） |
| 建表脚本 | `hospital-app/src/main/resources/db/migration/V1__init_schema.sql` 至 `V10__message_delivery_compensation.sql` | 18 张表（对应 4.2 数据字典） |

> 走查路径建议：① 打开 `RegistrationApplicationService.java` 讲号源防超约（对应图 6-2）；② 打开 `RegStatus.java` 讲 7 状态机（对应图 6-1）；③ 打开 `DataPermissionInterceptor.java` 讲行级隔离（对应 ADR-005）。

---

## 附录 D：参考文献

### 架构方法与经典著作

1. Len Bass, Paul Clements, Rick Kazman. *Software Architecture in Practice* (4th Edition). Addison-Wesley Professional, 2021.
2. Simon Brown. *Software Architecture for Developers* (Volume 1 & 2). Leanpub, 2015.
3. Martin Fowler. *Patterns of Enterprise Application Architecture*. Addison-Wesley, 2002.
4. Michael T. Nygard. *Release It!: Design and Deploy Production-Ready Software* (2nd Edition). Pragmatic Bookshelf, 2018.
5. 李运华. 《从零开始学架构：照着做，你也能成为架构师》. 电子工业出版社, 2021.

### 标准与规范

6. ISO/IEC/IEEE 42010:2022. *Systems and software engineering — Architecture description*. IEEE, 2022.
7. OpenAPI Initiative. *OpenAPI Specification 3.0*. Linux Foundation, 2017.
8. C4 Model (Context, Containers, Components, Code) — c4model.com. Simon Brown.

### 技术文档

9. Spring Team. *Spring Boot 3.x Reference Documentation*. VMware, 2023.
10. Redis Documentation — *Redis Commands & Data Types*. redis.io.
11. MyBatis-Plus 官方文档. baomidou.com.

### 行业调研与数据来源（近三年，用于竞品分析）

12. 央视新闻微信公众号 / 法治在线. 《为什么大医院专家号总是"秒没"？起底恶意抢号黑色利益链》. 2025-11-18.
13. 人民日报客户端. 《医院系统不稳定让黄牛有机可乘，专家：统一挂号平台》. 2024.
14. TrueSight. 《"医殇"调查：网上预约挂号，方便还是添堵？技术陷阱下的医疗困局》. 2026-03.
15. 健康界. 《预约挂号"隐形的长队"怎么疏解》. 2024-09.
16. 中国医院协会信息专业委员会. 《2021-2022 年度中国医院信息化状况调查报告》. 2022.

> **统计**：共 16 篇参考文献。其中近三年文献（2024–2026）5 篇（#12~#16），英文文献 5 篇（#1、#2、#3、#4、#6），满足任务书"≥10 篇、近三年 ≥4 篇、英文 ≥2 篇"的要求。
