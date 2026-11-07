---
name: hospital-project-scaffold
description: 初始化"医院挂号管理系统"项目的目录结构与开发规范。当用户要求"初始化项目/搭建骨架/创建工程/准备开发环境/还原项目结构"，
  或新环境需要一键生成 6 大模块（用户权限、排班、挂号、就诊、消息、统计）的分层目录、依赖清单、配置文件模板时使用。
  生成的结构严格遵守"接入层 controller → 应用层 application → 领域层 domain → 基础设施层 infrastructure"单向依赖约束，
  后端采用 Spring Boot 3 + Java 17 + MyBatis-Plus，前端 Vue 3 + Element Plus。
---

# 医院挂号管理系统 · 项目脚手架

## 1. 适用场景
- 全新环境下初始化项目，一键还原 6 大模块的分层目录结构
- 生成 `pom.xml` / `application.yml` / `docker-compose.yml` 等基础配置
- 生成分层依赖校验脚本与 Git 规范配置

## 2. 前置条件
执行前必须确认（缺少则先询问，不得臆造）：
1. 项目根目录路径（如 `hospital-registration/`）
2. 包名根（本项目统一为 `com.hospital`）
3. 6 大模块是否全部初始化，还是仅初始化指定模块

## 3. 执行步骤
1. 运行 `scripts/init-project.sh` 创建目录骨架（backend 6 模块 + frontend）
2. 生成每个模块的四层包结构：`controller/ application/ domain/ infrastructure/`
3. 生成根 `pom.xml`（父工程）+ 各模块 `pom.xml`（继承父工程）
4. 生成 `application.yml`（dev/test/prod 三份，密钥走环境变量）
5. 生成 `docker-compose.yml`（MySQL + Redis + 后端 + Nginx）
6. 复制 `check-layering.py` 到 backend 根目录
7. 初始化 Git 仓库，写入 `.gitignore`（排除 target/ node_modules/ 等）

## 4. 本项目强制约束（违反即为错误）
- **必须**按 6 大模块划分独立 Maven 子模块，禁止把所有代码堆在一个模块
- **禁止**在 `domain` 层出现任何 `org.springframework.*`、`com.baomidou.*` import
- 包结构必须为四层：`controller`（接入层）、`application`（应用层）、`domain`（领域层）、`infrastructure`（基础设施层）
- 统一包名根 `com.hospital`，模块包名如 `com.hospital.registration`
- 密钥（数据库密码、JWT 密钥）**禁止**明文写入配置文件，必须用 `${ENV_VAR}` 占位
- 数据库迁移用 Flyway，脚本统一放 `resources/db/migration/`，命名 `V{版本}__{描述}.sql`
- **禁止**子模块 artifactId 与父工程 artifactId 同名（Maven reactor 无法唯一标识模块，报 "duplicated in the reactor"）

## 5. 输出物
- `backend/` 下 6 个模块目录 + `hospital-app` 启动模块，共 7 个子模块
- `pom.xml`（父）+ 各模块 `pom.xml`
- `application-{dev,test,prod}.yml`
- `docker-compose.yml`、`.gitignore`
- `scripts/check-layering.py`、`scripts/init-project.sh`

## 6. 自检清单
- [ ] 目录结构与开发视图 V2 的目录树**完全一致**
- [ ] 6 大模块 + app 启动模块齐全，无遗漏
- [ ] 每个模块四层包结构完整
- [ ] `mvn -q compile` 通过（骨架可编译）
- [ ] 无明文密钥，`application.yml` 中只有环境变量占位
- [ ] `.gitignore` 已排除 `target/`、`node_modules/`、`.idea/`

## 7. 常见错误与反例

**错误 1：模块划分错误，把 6 个模块塞进一个包**
```java
// 错误：所有模块平铺在一个模块里
com.hospital.controller.UserController
com.hospital.controller.ScheduleController
```
```java
// 正确：按模块划分独立子模块
com.hospital.auth.controller.AuthController      // 用户权限模块
com.hospital.schedule.controller.ScheduleController // 排班模块
com.hospital.registration.controller.RegistrationController // 挂号模块
```
模块必须对应限界上下文，这是任务书 2.2"简单 CRUD 拆分不算模块"的硬性要求。

**错误 2：密钥明文写进 yml**
```yaml
# 错误
spring.datasource.password: 123456
```
```yaml
# 正确
spring.datasource.password: ${DB_PASSWORD}
```

**错误 3：domain 层引入框架**
领域实体一旦依赖 Spring/MyBatis，就无法脱离容器做单元测试，破坏分层意义（详见 ADR-008 的依赖规则）。

**错误 4：子模块与父工程 artifactId 同名**
```xml
<!-- 错误：父工程与挂号模块同名 -->
<parent>...<artifactId>hospital-registration</artifactId>...</parent>
<modules><module>hospital-registration</module></modules>
```
```xml
<!-- 正确：挂号模块改名，保持 reactor 内唯一 -->
<artifactId>hospital-registration-core</artifactId>
```
子模块与父工程同名会导致 Maven reactor 无法唯一寻址，构建直接失败。
