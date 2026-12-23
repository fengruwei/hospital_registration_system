# Skill 使用记录（usage-log）

> 评分看的是反思，不是流水账。每次记录必须包含"AI 生成了什么 / 我改了什么 / 为什么"。  
> 要求 ≥5 次，体现"发现问题 → 改进 Skill"的迭代闭环。

---

## 使用记录汇总表

| 日期         | 场景                       | 使用的 Skill                 | AI 产出的问题                                                                | 我的修正                                                                    | Skill 是否改进                     |
| ---------- | ------------------------ | ------------------------- | ----------------------------------------------------------------------- | ----------------------------------------------------------------------- | ------------------------------ |
| 2026-10-28 | 初始化后端多模块骨架               | hospital-project-scaffold | 根模块与挂号模块 artifactId 同名冲突，Maven 报 "duplicated in the reactor"            | 挂号模块改名为 `hospital-registration-core`，同步父 pom 依赖声明                       | 是（补"模块 artifactId 禁止与父工程同名"约束） |
| 2026-10-29 | 生成用户权限模块 + 行级数据权限        | hospital-module-generator | 数据权限拦截器对所有 SQL 注入过滤条件，SQL 错位成 `WHERE id = ? AND id = ? AND user_id = ?` | 改为白名单方式，仅对 `selectList/selectPage/selectMaps/selectCount` 生效            | 是（补"数据权限插件只对列表查询生效"约束）         |
| 2026-10-30 | 生成认证过滤器 + 医生行级隔离         | hospital-module-generator | 登录过滤器未填充 doctorId，医生查询过滤条件为 null → 全量可见（安全漏洞）                           | 新增 DoctorIdMapper，登录时按角色查档填充角色专属 ID                                     | 是（补"登录过滤器需填充角色专属 ID"约束）        |
| 2026-11-01 | 生成种子数据 + 密码哈希            | hospital-module-generator | 凭记忆写 BCrypt 哈希，与 `123456` 不匹配，登录恒 401                                   | 用 bcrypt 实际生成哈希，重建数据库重新迁移                                               | 是（补"种子数据密码哈希必须实际验证"约束）         |
| 2026-11-02 | 生成实体 + MyBatis-Plus 插件配置 | hospital-module-generator | 实体加了 `@Version` 却漏配乐观锁插件，报 "MP_OPTLOCK_VERSION_ORIGINAL not found"      | 补 `OptimisticLockerInnerInterceptor` 插件注册                               | 是（补"@Version 必须配乐观锁插件"约束）      |
| 2026-11-03 | 抽取通用 PageResult 分页对象     | hospital-module-generator | `PageResult` 引用 MyBatis-Plus 的 `IPage`，污染 common 模块的 ORM 依赖             | 改为纯 POJO `of(List, total, pageNum, pageSize)`，调用方改传 page.getRecords() 等 | 是（补"common 模块不得依赖 ORM"约束）      |
| 2026-11-03 | 补齐管理员科室/医生 CRUD           | hospital-module-generator | 只创建 `t_doctor` 档案，未同步创建登录账号、`t_user_role`，且删除科室会破坏历史引用                 | 新增医生账号应用服务，在同一事务内写 `t_user + t_user_role + t_doctor`；删除改逻辑停用并校验在岗医生 | 是（补"账号+档案双表创建同事务"约束）           |
| 2026-11-08 | 管理员排班/公告与支付链路修复        | hospital-module-generator | 前端支付只提示成功未调用后端；支付单号与业务订单号不一致；排班默认必须选科室；菜单颜色值非法 | 增加排班全量分页接口、公告草稿/发布/撤回、查询重置；支付统一使用 orderNo；修复菜单文字颜色 | 是（补"支付标识统一"约束）               |
| 2026-11-05 | 代码→文档反向同步                | hospital-arch-doc-sync    | 文档模块名与代码包名脱节（"用户与权限" vs `auth`）                                         | 建立中文名↔包名映射表，回填逻辑视图 3.7 与数据字典                                            | 是（补"模块名与包名映射需显式声明"约束）          |
| 2026-11-30 | P0 安全与一致性加固               | hospital-module-generator + hospital-arch-doc-sync | 注册未绑定患者角色；接口默认放行；单号查询缺少归属校验；号源锁重新查询“最新锁定行”在并发下可能串号 | 注册绑定 PATIENT；接口默认认证并按角色授权；支付/取消/查询校验归属；改为具体号源行锁；检查所有 updateById 影响行数 | 否（记录 check-layering.py 子目录漏检问题） |
| 2026-11-30 | P1 明确缺失功能补齐               | hospital-module-generator + hospital-arch-doc-sync | RBAC 只有表没有维护入口；号源余量使用总数假数据；密码只有修改没有重置；支付只有成功通知 | 增加 RBAC 接口和页面；增加号源余量/详情接口；Redis 一次性验证码重置；增加 SUCCESS/FAILED 支付回调与失败消息 | 否 |
| 2026-11-30 | P1 架构与运行韧性补齐 | hospital-project-scaffold + hospital-module-generator | Compose 公开 3306/18080；Redis 故障会中断号源扣减；没有限流、traceId、指标、备份；分层脚本漏检子目录 | 增加 Nginx/前端镜像和备份服务；只暴露 80/443；实现 Redis 降级、双路限流、traceId、Actuator；递归修复分层脚本 | 是（补递归分层校验约束） |
| 2026-12-14 | FR-22 口径、密码重置与安全/性能验收 | hospital-module-generator + hospital-arch-doc-sync | 归档文案误导 FR-22；密码重置缺发送端口；JWT 缺 `jti/nonce` 与写请求防重放；敏感字段明文；NFR 缺 P95 数据；Testcontainers 被 Docker 29 API 兼容问题跳过 | 统一为就诊记录保存；增加短信 Mock 与两步重置页面；JWT 7200 秒 + `jti/nonce` + Redis/本地降级防重放；脱敏值 + SHA-256 索引及 V7 迁移；新增 k6 脚本并实测 80 RPS；使用 `-Dapi.version=1.44` 真实跑通 100 并发测试 | 否（记录 Docker 29 兼容参数，未修改通用分层约束） |
| 2026-12-15 | 状态闭环、幂等、权限码与运行验收补齐 | hospital-module-generator + hospital-arch-doc-sync | 超时关单只改挂号单导致号源永久锁定；支付成功后号源未占用；取消不退款；同患者可重复挂号；RBAC 权限码未参与鉴权；缓存/补偿/监控/备份/CI 与文档不一致 | 补齐支付关闭/退款与号源状态机；增加 `Idempotency-Key` + 活动预约唯一键；接口按角色+权限码鉴权并移除生产默认密钥；补缓存 TTL 抖动、异步消息补偿、Prometheus 告警、6 小时备份+恢复脚本、GitHub Actions 与 Playwright E2E；同步 18 表数据字典和五视图文档 | 是（回写幂等、定时任务闭环、权限码、缓存降级、异步补偿约束） |

> 上表 14 条均为编码落地阶段真实发生的修复，非模板示例。每条记录下方有对应代码文件与 SKILL.md 改动支撑。

---

## 详细记录

### 记录 1｜2026-10-28　初始化后端多模块骨架

- **使用的 Skill**：hospital-project-scaffold
- **AI 初次产出**：按 `init-project.sh` 生成了 6 大模块 + `hospital-app` 启动模块的父 pom 骨架。但根工程 artifactId 用了 `hospital-registration`，挂号模块也用了同名 artifactId，Maven 构建直接报错：
  ```
  [ERROR] 'artifactId' with value 'hospital-registration' does not match a valid id pattern.
  ... duplicated in the reactor
  ```
- **我的修正**：
  1. 挂号模块 artifactId 改为 `hospital-registration-core`
  2. 同步修改父 pom 的 `<dependencyManagement>`，以及 visit/message/statistics/app 四个模块对挂号模块的依赖声明
- **为什么**：Maven 多模块工程中，子模块与父工程 artifactId 同名会导致 reactor 无法唯一标识模块（对应 ADR-007 模块化拆分，模块边界必须可唯一寻址）。
- **对 Skill 的改进**：在 `project-scaffold/SKILL.md` 强制约束补第 7 条"子模块 artifactId 禁止与父工程同名"。

### 记录 2｜2026-10-29　生成用户权限模块 + 行级数据权限

- **使用的 Skill**：hospital-module-generator
- **AI 初次产出**：生成了 MyBatis-Plus 行级数据权限拦截器 `DataPermissionInterceptor`，但 handler 对**所有** SQL 操作（含 `selectById`、`selectOne`、`updateById`）都注入 `user_id = ?` 过滤条件，导致查询 SQL 错位：
  ```sql
  -- 期望：SELECT * FROM t_registration WHERE id = ?
  -- 实际：SELECT * FROM t_registration WHERE id = ? AND id = ? AND user_id = 4
  ```
  运行时报 `No value specified for parameter 13`。
- **我的修正**：handler 改为**白名单方式**——仅对 `selectList`、`selectPage`、`selectMaps`、`selectCount` 四个列表/分页查询注入数据权限，其余操作直接返回 null 跳过。
- **为什么**：行级隔离只应对"列表查询"做范围过滤，单条主键查询/更新本身已被业务校验约束；对所有操作注入会导致参数错位（对应 ADR-002 RBAC 行级隔离，隔离边界只作用于查询范围）。
- **对 Skill 的改进**：在 `module-generator/SKILL.md` 强制约束补第 11 条，并在常见错误加"反例 5：数据权限插件对所有 SQL 注入过滤条件"。

### 记录 3｜2026-10-30　生成认证过滤器 + 医生行级隔离

- **使用的 Skill**：hospital-module-generator
- **AI 初次产出**：生成了 `JwtAuthenticationFilter`，能解析 JWT 并填充 `UserContext` 的 userId 和角色，但**没有为医生角色填充 doctorId**。结果医生端查询排班/就诊时，行级权限的过滤条件为 null，变成**全量可见**——这是真实的安全漏洞（医生可看其他医生的数据）。
- **我的修正**：
  1. 新增 `DoctorIdMapper`（在 auth 模块内查询医生档案 ID，避免反向依赖 schedule 模块）
  2. 登录过滤器里，若角色含 `DOCTOR`，则查档填充 `loginUser.setDoctorId(...)`
- **为什么**：行级隔离依赖登录态携带的角色专属业务 ID（doctorId），缺失即失效（对应 ADR-002 行级数据隔离与 ADR-006 认证授权，权限边界不能由前端兜底）。
- **对 Skill 的改进**：在 `module-generator/SKILL.md` 强制约束补第 12 条"登录过滤器需按角色填充专属 ID"，常见错误加"反例 6：行级隔离字段未在登录态填充"。

### 记录 4｜2026-11-01　生成种子数据 + 密码哈希

- **使用的 Skill**：hospital-module-generator
- **AI 初次产出**：在 `V2__seed_data.sql` 里凭记忆写了一个 BCrypt 哈希当作 `123456` 的密文，实际哈希与明文不匹配，导致三个角色登录全部返回 401。
- **我的修正**：
  1. 用 `bcrypt` 实际生成 `123456` 的正确哈希 `$2a$10$rvDTpspt1SoW8anBueLUGOFf9P5LSPHAAJ/Y2zHu6UdQLSJJSf2Q2`
  2. 重建数据库，重新执行 Flyway 迁移
- **为什么**：BCrypt 哈希带随机盐，不能凭记忆/复制他人哈希，必须以实际明文跑一次生成（对应 ADR-005 密码 BCrypt 加密，种子数据同样要走真实加密流程）。
- **对 Skill 的改进**：在 `module-generator/SKILL.md` 强制约束补第 13 条"种子数据密码哈希必须实际生成并验证登录"。

### 记录 5｜2026-11-02　生成实体 + MyBatis-Plus 插件配置

- **使用的 Skill**：hospital-module-generator
- **AI 初次产出**：实体类加了 `@Version` 乐观锁字段，但 MyBatis-Plus 配置类里只注册了分页插件和数据权限插件，**漏了乐观锁插件**。更新时直接报错：
  ```
  Parameter 'MP_OPTLOCK_VERSION_ORIGINAL' not found
  ```
- **我的修正**：在 `MybatisPlusConfig` 中补注册 `OptimisticLockerInnerInterceptor`，与分页、数据权限插件并列。
- **为什么**：`@Version` 只是声明，乐观锁拦截器是使声明生效的执行组件，二者缺一不可（对应 ADR-004 乐观锁并发控制，号源防超约的第二道防线依赖它）。
- **对 Skill 的改进**：在 `module-generator/SKILL.md` 强制约束补第 14 条"@Version 字段必须同时注册乐观锁插件"，常见错误加"反例 7：只加 @Version 不配插件"。

### 记录 6｜2026-11-03　抽取通用 PageResult 分页对象

- **使用的 Skill**：hospital-module-generator
- **AI 初次产出**：在 common 模块生成 `PageResult` 时，为其加了 `public static <T> PageResult<T> of(IPage<T> page)` 静态方法，导致 common 模块反向依赖 MyBatis-Plus 的 `IPage`，污染了公共模块的依赖边界。
- **我的修正**：
  1. 删除 `of(IPage)` 方法，改为纯 POJO 的 `of(List<T> records, long total, long pageNum, long pageSize)`
  2. 所有调用方改为 `PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize())`
- **为什么**：common 模块作为被所有模块依赖的底层公共库，不得引入任何 ORM 依赖，否则会反向泄漏到领域层（对应 ADR-008 依赖倒置，公共模块保持零框架依赖）。
- **对 Skill 的改进**：在 `module-generator/SKILL.md` 强制约束补第 15 条"common 模块不得依赖 ORM/框架"。

### 记录 7｜2026-11-05　代码→文档反向同步

- **使用的 Skill**：hospital-arch-doc-sync
- **AI 初次产出**：文档里写"用户与权限管理模块"，代码包名却是 `com.hospital.auth`，模块中文名与包名没有显式映射，评审"抽查对不上"有扣分风险。
- **我的修正**：
  1. 建立中文名↔包名映射表（auth → 用户与权限，schedule → 科室与排班……）
  2. 用 `scan-structure.py` / `scan-tables.py` 扫描结果回填逻辑视图 3.7 依赖矩阵与数据视图 4.2 数据字典
- **为什么**：任务书 6.2 明确"目录结构、分层、模块边界抽查不一致每处扣 2 分"，文档与代码必须以扫描结果为准（对应 ADR-001 单体分层与模块边界约定）。
- **对 Skill 的改进**：在 `arch-doc-sync/SKILL.md` 常见错误补充"反例 4：模块中文名与包名缺少显式映射声明"。

### 记录 8｜2026-11-03　补齐管理员科室/医生 CRUD

- **使用的 Skill**：hospital-module-generator
- **AI 初次产出**：只考虑了医生档案 `t_doctor` 的增删改，没有同步维护医生登录账号 `t_user` 和角色关联 `t_user_role`；科室删除也准备直接物理删除，可能破坏已有排班、号源和挂号单引用。
- **我的修正**：
  1. 新增 `DoctorAccountApplicationService`，在同一个 application 事务内创建登录账号、绑定 `DOCTOR` 角色、写入医生档案
  2. 科室与医生删除统一改为逻辑停用；科室存在在岗医生时返回 409，避免产生悬空引用
  3. 新增管理员接口 `/api/admin/depts`、`/api/admin/doctors`，并用 JWT 角色写入 Spring Security 上下文，限制 `ADMIN` 访问
- **为什么**：医生不是单一档案，而是“账号 + 角色 + 档案”的组合；跨表创建必须同事务，删除必须考虑历史业务数据引用（对应 ADR-005 认证授权与 ADR-008 模块边界）。
- **对 Skill 的改进**：在 `module-generator/SKILL.md` 强制约束补第 16 条“账号+业务档案双表创建必须在同一 application 事务内完成，删除优先逻辑停用并校验引用”。

### 记录 9｜2026-11-08　管理员排班/公告与支付链路修复

- **使用的 Skill**：hospital-module-generator
- **AI 初次产出**：前端支付按钮只弹“支付成功”而未调用后端；支付单生成独立 `out_trade_no`，页面却传业务 `order_no`，后端支付接口返回 404；排班管理必须先选科室才能看到数据；侧栏 `text-color="#rgba(...)"` 为非法颜色值，文字回退为黑色。
- **我的修正**：
  1. 支付统一以业务订单号 `orderNo` 作为模拟支付单号，并同步前后端参数
  2. 新增管理员排班全量分页接口，默认按 `work_date DESC, period DESC` 排序
  3. 新增管理员公告草稿、编辑、发布、撤回；公告发布后只允许撤回
  4. 科室/医生/排班查询增加重置按钮
  5. 修正菜单颜色值并补 hover/active 对比度
- **为什么**：支付状态迁移必须真实调用后端；统一业务订单号避免前后端标识错位；公告需要审计边界；菜单对比度影响可用性。
- **对 Skill 的改进**：在 `module-generator/SKILL.md` 补“支付业务订单号与支付单号必须统一或显式映射，模拟支付也必须走真实状态迁移”。

---

### 记录 10｜2026-11-30　P0 安全与一致性加固

- **使用的 Skill**：hospital-module-generator + hospital-arch-doc-sync
- **AI 初次产出**：识别出注册未绑定患者角色、接口默认放行、支付/取消/订单查询缺少归属校验，以及号源锁重新查询“最新锁定行”可能串号。
- **我的修正**：
  1. 注册事务内写入 `t_user_role` 的 `PATIENT` 角色
  2. 安全策略改为默认认证，并按患者、医生、管理员逐接口授权
  3. 支付、取消、订单查询增加当前用户归属校验
  4. domain 层定义 `SourceLockRepository`，infrastructure 使用 `SELECT ... FOR UPDATE SKIP LOCKED` 获取具体号源 ID 后再条件更新
  5. 所有 `updateById` 检查影响行数，冲突时抛出 409
  6. 新增 Testcontainers 100 并发请求测试和安全角色测试
- **为什么**：P0 风险集中在越权访问和并发串号；仅依赖 Controller 判断或重新查询“最新锁定行”不能保证安全与一致性。
- **对 Skill 的改进**：未修改 Skill；记录 `check-layering.py` 仅识别目录名恰好为 `domain`，对 `domain/service` 存在漏检，后续应修复扫描逻辑。

---

### 记录 11｜2026-11-30　P1 明确缺失功能补齐

- **使用的 Skill**：hospital-module-generator + hospital-arch-doc-sync
- **AI 初次产出**：RBAC 只有初始化和读取逻辑，没有管理员维护入口；号源页面把 `totalNum` 当作余量；密码只能修改不能重置；支付只有成功事件。
- **我的修正**：
  1. 新增角色、权限、用户列表和两类分配接口，并增加管理员 RBAC 页面
  2. 新增号源余量与可用号源详情接口，前端查询真实余量
  3. 使用 Redis 保存 5 分钟有效的 6 位一次性验证码，原子读取删除后重置密码
  4. 新增管理员支付回调，区分 `SUCCESS/FAILED`，分别发送成功和失败站内消息
  5. 将“就诊记录已归档”改为“就诊记录已保存，就诊已完成”
- **为什么**：补齐架构功能清单中的明确缺口，同时避免把“完成就诊”误称为 FR-22 归档。
- **对 Skill 的改进**：未修改 Skill；验证继续沿用先 OpenAPI 契约、后分层实现和文档同步流程。

---

### 记录 12｜2026-11-30　P1 架构与运行韧性补齐

- **使用的 Skill**：hospital-project-scaffold + hospital-module-generator
- **AI 初次产出**：Compose 直接暴露 MySQL 3306 和后端 18080；Redis 不可用会直接阻断号源锁；缺少限流、traceId、指标和备份；分层脚本只检查目录名恰好为 `domain`。
- **我的修正**：
  1. 增加前端多阶段构建和 Nginx HTTP/HTTPS，只发布 80/443
  2. 增加 MySQL 定时备份、gzip 校验和保留策略
  3. 号源锁 Redis 故障后回退 MySQL 行锁；限流 Redis 故障后回退本地固定窗口
  4. 增加 `X-Trace-Id`/MDC、Actuator health/metrics/prometheus
  5. 分层脚本递归识别 `domain/service` 等子目录，并修正跨模块 import 解析
  6. 将 domain 实体去 MyBatis 注解、上层直连 mapper 改为 domain repository 端口
- **为什么**：部署边界、故障降级、可观测性和依赖方向必须由代码与可执行校验共同保证，不能只写在文档里。
- **对 Skill 的改进**：在 `module-generator/SKILL.md` 增加分层脚本递归检查和排除测试源码的约束及反例。

---

### 记录 13｜2026-12-14　FR-22 口径、密码重置与安全/性能验收

- **使用的 Skill**：hospital-module-generator + hospital-arch-doc-sync
- **AI 初次产出**：FR-22 仍残留“归档”表述；密码重置只有 Redis 存储没有发送适配器；JWT 缺少 `jti/nonce` 和写请求防重放；手机号、身份证号仍直接存库；NFR-01/NFR-02 没有实测数据；Testcontainers 在本机被静默跳过。
- **我的修正**：
  1. 将医生端提示、接口说明、审计动作和架构文档统一为“就诊记录保存/就诊已完成”，保留未来冷热分离预留，不宣称已实现历史归档
  2. 新增 `PasswordResetCodeSender` 端口与 `MockSmsPasswordResetCodeSender` 适配器，前端新增 `/forgot-password` 两步页面和登录页入口
  3. JWT 改为 7200 秒并加入 `jti`/token `nonce`，认证后的写请求校验 `X-Request-Nonce`，Redis 去重并带本地降级
  4. 手机号、身份证号改为脱敏存储 + SHA-256 不可逆索引，新增 V7 迁移；`/api/auth/me` 不暴露哈希，医生编辑留空手机号不覆盖原值
  5. 并发测试覆盖 100 并发抢 1 个和 5 个号源；在 Docker 29 环境用 `-Dapi.version=1.44` 真实跑通全部 3 个 Testcontainers 用例
  6. 新增 k6 脚本和业务成功率指标，实测 NFR-01 P95 `79.09ms`、NFR-02 号源余量 P95 `14.85ms`，均满足阈值
- **为什么**：安全与一致性必须由真实迁移、接口校验和并发测试背书；FR-22 若沿用“归档”措辞会让评审核对功能范围时产生误解；性能指标不能只写在文档里，必须形成可复现的压测报告。
- **对 Skill 的改进**：未修改 Skill；记录 Docker Engine 29 与 Testcontainers 1.21.3 的 API 版本兼容参数，供后续 CI/CD 显式配置。

---

### 记录 14｜2026-12-15　状态闭环、幂等、权限码与运行验收补齐

- **使用的 Skill**：hospital-module-generator + hospital-arch-doc-sync
- **AI 初次产出**：超时关单只更新挂号单，支付单仍为待支付且号源永久锁定；支付成功后号源仍停留 LOCKED；取消已支付挂号无退款；同一患者可并发生成多张同排班挂号单；RBAC 页面可配权限但接口只判断角色；缓存、备份、CI/CD 和部署验收与文档存在差距。
- **我的修正**：
  1. 支付成功将号源 `LOCKED→OCCUPIED`；超时关单关闭支付单并释放号源；取消/停诊分别关闭或模拟退款支付单，新增退款/超时事件与通知
  2. 创建挂号要求 16-64 位 `Idempotency-Key`；数据库增加幂等唯一键与活动预约唯一键；订单号升级为 32 位防碰撞格式
  3. 管理员与业务接口按“角色 + 权限码”双重鉴权；生产配置和 Compose 移除默认密钥；补科室/医生归属、日期、号源数、金额等输入校验
  4. 增加排班列表/号源余量/可用号源缓存和 TTL 抖动；通知改异步线程池，失败落补偿表并定时重试；增加 traceId+spanId、Micrometer 指标、Prometheus/Alertmanager 规则、6 小时备份与恢复脚本、GitHub Actions、Playwright E2E 和部署检查清单
- **为什么**：一致性漏洞必须由应用事务、数据库约束和回归测试共同闭合；权限配置只有参与接口鉴权才有意义；运行能力和验收脚本必须可执行并与设计文档一致。
- **对 Skill 的改进**：在 `module-generator/SKILL.md` 增加幂等唯一约束、定时任务关联状态闭环、RBAC 权限码鉴权、缓存降级和异步补偿五条强制约束。

---

### 记录 15｜2026-12-23　上线前契约、可观测性、告警、备份与发布流水线补齐

- **使用的 Skill**：hospital-module-generator + hospital-arch-doc-sync
- **AI 初次产出**：静态 OpenAPI 只覆盖 39/54 个操作；前端缺少停诊取消/爽约筛选和超时/退款消息类型；异步消息线程丢失 traceId/spanId；限流直接信任可伪造的 `X-Forwarded-For` 首段；Alertmanager 无外发配置；异地备份未提供单次校验；缺少 CD 发布和依赖漏洞扫描工作流。
- **我的修正**：
  1. 将静态 OpenAPI 补全至 54/54，并同步文档中的 FR-22 与爽约口径
  2. 前端补齐状态筛选和消息类型映射，E2E 扩展到 7 条
  3. 异步线程池增加 MDC `TaskDecorator`；Nginx 覆写来源头、应用优先信任 `X-Real-IP`
  4. Alertmanager 支持 `ALERT_WEBHOOK_URL` 渲染 Webhook 配置，rclone 备份支持单次校验与可配置远端
  5. 新增手动确认的 `Deploy` SSH 工作流、周度 OWASP dependency-check 工作流和 Maven `security` profile
- **为什么**：上线验收不仅要求业务代码可运行，还要求接口契约、可观测链路、网关安全边界、告警外发、备份可验证和发布流程可审计；这些能力必须由代码、配置或可执行流水线固化。
- **对 Skill 的改进**：在 `module-generator/SKILL.md` 增加“跨线程任务透传 MDC”和“限流 IP 只信任网关覆写头”两条强制约束。

---

## 迭代闭环小结

| 阶段         | 发现问题数 | 已回写 SKILL.md 约束数 |
| ---------- | ----- | ---------------- |
| 骨架初始化      | 1     | 1                |
| 权限模块（行级隔离） | 2     | 2                |
| 种子数据/密码    | 1     | 1                |
| 并发控制（乐观锁）  | 1     | 1                |
| 公共模块依赖     | 1     | 1                |
| 文档同步       | 1     | 1                |
| 管理员基础数据 CRUD | 1     | 1                |
| 管理员排班/公告与支付修复 | 1     | 1                |
| P0 安全与一致性加固 | 1     | 0                |
| P1 明确缺失功能补齐 | 1     | 0                |
| P1 架构与运行韧性补齐 | 1     | 1                |
| P0/P1 安全与性能验收 | 1     | 0                |
| 状态闭环、幂等与运行验收 | 1     | 1                |
| 上线前契约与运维交付补齐 | 1     | 1                |
| **合计**     | **15** | **12**           |

> 每次发现问题均形成了"AI 产出 → 修正 → 回写 Skill"的完整闭环，SKILL.md 的约束条目可逐条与上表交叉核对。
