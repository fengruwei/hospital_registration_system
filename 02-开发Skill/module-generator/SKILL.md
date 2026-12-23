---
name: hospital-module-generator
description: 在"医院挂号管理系统"中按四层架构生成新的业务模块或为已有模块补充接口。当用户要求"新增/创建/添加 XX 功能、模块、接口"，
  或需要生成 Controller、ApplicationService、Domain 实体、Repository、DTO、Flyway 迁移脚本、单元测试时使用。
  生成代码严格遵守"controller → application → domain → infrastructure"单向依赖约束，
  统一返回 Result<T>，业务异常抛 BizException，事务仅标注在 application 层。
---

# 医院挂号管理系统 · 业务模块生成器

## 1. 适用场景
- 新增一个业务模块（如"检查预约""药品目录"）
- 为已有 6 大模块（auth/schedule/registration/visit/message/statistics）补充接口
- 生成对应的 Flyway 迁移脚本与单元测试

## 2. 前置条件
生成前必须确认（缺少则先向用户询问，不得臆造）：
1. 模块名（大驼峰，如 `CheckReservation`）、所属限界上下文（对应 6 大模块之一）
2. 涉及的领域实体与关键字段（对应数据字典）
3. 接口清单（方法、路径、请求/响应字段）
4. 是否涉及状态流转（若涉及，需先确认状态枚举，如挂号单 7 状态）

## 3. 执行步骤
1. 在 `docs/api/openapi.yaml` 中登记接口定义（先写契约，后写代码）
2. 按 `templates/` 生成四层代码骨架
3. 逐层填写：
   - `XxxController`：仅做参数校验与路由，**不写业务逻辑**
   - `XxxApplicationService`：用例编排，事务边界标注在此
   - `Xxx`（领域实体/领域服务）：纯业务规则，不依赖框架
   - `XxxRepository`：接口定义在 domain 层，实现在 infrastructure 层
4. 生成 Flyway 迁移脚本，命名 `V{版本}__{描述}.sql`
5. 运行 `scripts/check-layering.py` 校验依赖方向
6. 生成单元测试（正常流程 + 边界 + 异常，≥3 个用例）
7. 更新 `docs/api/openapi.yaml` 的实际实现说明

## 4. 本项目强制约束（违反即为错误）
- **禁止** Controller 直接调用 Repository，必须经过 ApplicationService
- **禁止** domain 层出现 Spring、MyBatis、Servlet 等框架注解（`import org.springframework.*`、`com.baomidou.*` 一律不允许）
- **禁止** infrastructure 层反向依赖 application 层
- 所有对外接口统一返回 `Result<T>`，业务异常抛 `BizException` 由 `GlobalExceptionHandler` 转换
- `@Transactional` 只能标注在 `application` 层 public 方法上
- 日志使用 `@Slf4j`，禁止 `System.out.println`，禁止打印手机号/身份证号
- 金额用 `BigDecimal`，禁止 `double`；时间用 `LocalDateTime`，禁止 `Date`
- 状态用枚举，禁止魔法数字（如挂号单 status 禁止直接写 `1`、`2`）
- 所有查询必须分页，禁止无条件全表查询
- 密码 BCrypt 加密，密钥不落库，敏感字段脱敏
- 涉及“登录账号 + 业务档案”双表创建时，必须在同一个 application 事务内完成账号、角色关联、档案写入；删除优先逻辑停用并校验引用
- 支付链路的业务订单号与支付单号必须统一或显式映射，前端不得只传一个后端无法定位支付单的编号；模拟支付也要走真实状态迁移
- 行级数据权限拦截器**只对列表/分页查询生效**（`selectList`/`selectPage`/`selectMaps`/`selectCount`），禁止对 `selectById`/`selectOne`/`updateById` 注入过滤条件（否则 SQL 参数错位）
- 登录过滤器（JwtAuthenticationFilter）必须**按角色填充角色专属业务 ID**（如医生填 doctorId），否则行级隔离过滤条件为 null → 全量可见（安全漏洞）
- 种子数据中的 BCrypt 密码哈希**必须实际生成并验证登录**，禁止凭记忆复制哈希（BCrypt 带随机盐，错误哈希会导致恒 401）
- 实体类加 `@Version` 时**必须同时注册** `OptimisticLockerInnerInterceptor` 乐观锁插件，二者缺一不可
- common 模块**不得依赖 ORM/框架**（禁止出现 `IPage`、`com.baomidou.*`），分页结果用纯 POJO `PageResult.of(List, total, pageNum, pageSize)`
- 分层校验必须递归遍历 `domain/service`、`controller/v1` 等所有子目录；同层内部 import 允许，测试源码不参与生产分层检查
- 创建类写接口必须具备幂等设计：客户端 `Idempotency-Key` + 数据库唯一约束兜底；同患者同排班需有活动预约唯一键，禁止只依赖前端防连点
- 定时任务不得只改单表状态：关单/爽约等任务必须调用 application 用例，同步完成支付单、号源、通知等关联状态闭环
- RBAC 角色权限配置必须真正参与接口鉴权（角色 + 权限码双重校验），不能只做管理页面
- Redis 缓存必须设置随机抖动 TTL、明确失效时机并在故障时降级查库；并发计数出现负数必须记录指标
- 事务提交后的异步事件必须有立即重试和持久化补偿，禁止吞掉处理器异常
- 跨线程异步任务必须通过 `TaskDecorator` 透传并恢复 MDC（traceId/spanId），否则异步日志无法关联原请求
- 限流客户端 IP 只信任入口网关覆写后的 `X-Real-IP`/`X-Forwarded-For`；网关不得追加客户端可控的代理头，应用禁止直接信任请求头首段

## 5. 输出物
- `XxxController.java`、`XxxApplicationService.java`、`Xxx.java`（领域实体）、`XxxRepository.java`（接口 + Impl）
- `XxxRequest.java` / `XxxResponse.java` DTO
- `V{版本}__create_xxx.sql`（Flyway 迁移脚本）
- `XxxApplicationServiceTest.java`（≥3 用例）
- OpenAPI 增量片段

## 6. 自检清单
- [ ] 依赖方向无反向引用（已跑 `check-layering.py` 通过）
- [ ] domain 层无框架 import
- [ ] 每个 public 方法有 Javadoc
- [ ] 无硬编码密钥、无魔法值（常量已提取）
- [ ] `mvn verify` 通过，单测覆盖率未下降
- [ ] 字段名与数据字典/ER 图一致

## 7. 常见错误与反例

**错误 1：Controller 里写业务逻辑**
```java
// 错误
@PostMapping("/registration")
public Result<Long> create(@RequestBody RegistrationReq req) {
    if (req.getAmount().compareTo(BigDecimal.ZERO) <= 0) throw new BizException("金额非法");
    Registration r = registrationRepository.save(convert(req)); // 直接调 Repository
    return Result.ok(r.getId());
}
```
```java
// 正确
@PostMapping("/registration")
public Result<Long> create(@Valid @RequestBody RegistrationReq req) {
    return Result.ok(registrationApplicationService.create(req));
}
```
业务规则应下沉到领域层或应用层，Controller 只负责参数校验与路由。

**错误 2：事务边界放在 Controller 或 Repository**
事务必须与应用层用例对齐，否则长事务会拖垮连接池。号源扣减 + 挂号单创建必须在同一个 application 层方法的事务内。

**错误 3：domain 层引入框架**
```java
// 错误
import org.springframework.stereotype.Component;
import com.baomidou.mybatisplus.annotation.TableName;
```
领域实体一旦依赖框架，就无法脱离容器做单元测试，也破坏了分层意义。

**错误 4：状态用魔法数字**
```java
// 错误
registration.setStatus(1); // 1 是什么状态？
```
```java
// 正确
registration.setStatus(RegStatus.WAITING_VISIT);
```
挂号单 7 状态必须用 `RegStatus` 枚举，禁止魔法数字。

**错误 5：数据权限插件对所有 SQL 注入过滤条件**
```java
// 错误：拦截器对 selectById 也注入 user_id，导致参数错位
// 生成 SQL：WHERE id = ? AND id = ? AND user_id = 4 → No value specified for parameter
public Expression getSqlSegment(...) {
    return new PlainSqlSegment("user_id = " + userId); // 无差别注入
}
```
```java
// 正确：白名单方式，仅对列表/分页/计数查询生效
if (!mappedStatementId.contains("selectList")
        && !mappedStatementId.contains("selectPage")
        && !mappedStatementId.contains("selectMaps")
        && !mappedStatementId.contains("selectCount")) {
    return null; // 其他操作跳过，不注入
}
```
行级隔离只作用于查询范围，单条主键查询/更新本身已有业务校验，不应重复注入。

**错误 6：行级隔离字段未在登录态填充**
```java
// 错误：登录过滤器只填充 userId 和角色，医生角色没有 doctorId
LoginUser loginUser = new LoginUser();
loginUser.setUserId(userId);
loginUser.setRoles(roles);
// 缺少 doctorId → 医生查询时过滤条件为 null，变成全量可见
```
```java
// 正确：医生角色查档填充角色专属 ID
if (roles.contains("DOCTOR")) {
    loginUser.setDoctorId(doctorIdMapper.selectDoctorIdByUserId(userId));
}
```
行级隔离依赖登录态携带角色专属业务 ID，缺失即失效，且不能用前端兜底。

**错误 7：只加 @Version 不配乐观锁插件**
```java
// 错误：实体加了 @Version，但配置类只注册了分页+数据权限插件
@Bean
public MybatisPlusInterceptor mybatisPlusInterceptor() {
    MybatisPlusInterceptor i = new MybatisPlusInterceptor();
    i.addInnerInterceptor(new PaginationInnerInterceptor());
    i.addInnerInterceptor(new DataPermissionInterceptor(handler));
    return i; // 漏了乐观锁 → MP_OPTLOCK_VERSION_ORIGINAL not found
}
```
```java
// 正确：补注册乐观锁插件
i.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
```
`@Version` 是声明，乐观锁拦截器是使声明生效的执行组件，缺一不可（号源防超约第二道防线依赖它）。

**错误 8：分层校验只匹配目录名恰好为 domain**
```python
# 错误：domain/service 和 domain/repository 会被漏掉
layer = os.path.basename(base)
```
```python
# 正确：检查路径中的任意层目录，并排除 src/test
if 'test' in path.parts:
    continue
layer = next((p for p in path.parts if p in ALLOWED_LAYER), None)
```
