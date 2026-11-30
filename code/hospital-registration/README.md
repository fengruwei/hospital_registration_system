# 医院挂号管理系统

> 《软件体系架构》课程大作业 · 单体分层架构（Modular Monolith）
> 技术栈：Spring Boot 3 + Java 17 + MyBatis-Plus / MySQL 8 / Redis 7 / Flyway

## 一、项目简介

为患者/医生/管理员提供全流程线上挂号，解决线下排队、缴费、提醒三大痛点。

- **6 大高内聚模块**：用户权限、科室医生排班、预约挂号、就诊记录、消息通知、数据统计
- **4 项复杂度全命中**：C1（RBAC+行级隔离）、C2（7状态挂号单状态机）、C3（定时任务+消息）、C4（统计看板）

## 二、快速启动（10 分钟可跑）

### 方式一：Docker Compose 一键启动（推荐）

```bash
# 1. 复制环境变量
cp .env.example .env
# 2. 编辑 .env，修改 DB_PASSWORD 和 JWT_SECRET
# 3. 一键启动
docker compose up -d --build
# 4. 查看日志
docker compose logs -f backend
```

启动后访问：
- 前端页面：http://localhost/
- 接口文档（Swagger）：http://localhost/swagger-ui.html
- 健康检查：http://localhost/actuator/health

Compose 仅对外暴露 Nginx 的 80/443；MySQL、Redis 和后端仅在 Docker 内部网络访问。

### 方式二：本地开发（Maven）

```bash
# 前置：本地 MySQL 8 + Redis 7（可单独 docker run）
docker run -d --name mysql -p 3306:3306 -e MYSQL_ROOT_PASSWORD=root mysql:8.0
docker run -d --name redis -p 6379:6379 redis:7-alpine

# 启动后端
cd hospital-registration
mvn spring-boot:run -pl hospital-app
```

## 三、测试账号（种子数据）

| 角色 | 用户名 | 密码 | 说明 |
|------|--------|------|------|
| 管理员 | admin | 123456 | 全量权限 |
| 医生 | doctor_li / doctor_wang | 123456 | 接诊、排班 |
| 患者 | patient_zhang / patient_chen | 123456 | 挂号、查记录 |

## 四、模块划分与包结构

```
hospital-registration/
├── hospital-common/        # 公共模块：Result、异常、枚举
├── hospital-auth/          # 用户与权限（C1）
├── hospital-schedule/      # 科室医生排班（C3）
├── hospital-registration/  # 预约挂号核心（C2/C3）
├── hospital-visit/         # 就诊记录
├── hospital-message/       # 消息通知 + 定时任务（C3）
├── hospital-statistics/    # 统计看板（C4）
└── hospital-app/           # 启动模块 + 全局配置 + Flyway
```

每个业务模块内部统一四层：`controller`（接入层）→ `application`（应用层）→ `domain`（领域层）→ `infrastructure`（基础设施层）。

## 五、核心设计

- **号源防超约**：Redis 原子 DECR（第一道防线）+ 数据库 `(schedule_id, source_no)` 唯一约束（兜底）
- **支付幂等**：`out_trade_no` 唯一约束，重复回调直接返回成功
- **7 状态状态机**：待支付→待就诊→已报到→已完成/爽约，异常支路取消/停诊取消
- **行级数据隔离**：MyBatis-Plus DataPermissionInterceptor 自动追加过滤条件

## 六、接口文档

SpringDoc 自动生成，覆盖 ≥80% 接口。启动后访问 `/swagger-ui.html`。

## 七、测试

```bash
mvn test
```

核心业务单测 ≥10 用例，覆盖：号源并发防超约、状态机迁移、支付幂等、行级隔离。
