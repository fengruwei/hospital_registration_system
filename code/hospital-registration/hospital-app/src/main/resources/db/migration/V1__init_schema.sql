-- =====================================================
-- V1__init_schema.sql
-- 医院挂号管理系统 · 初始建表脚本（14 张表）
-- 与《04-数据模型与ER图.md》数据字典完全一致
-- =====================================================

-- 1. 用户表
CREATE TABLE t_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(50)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(100) NOT NULL COMMENT '密码（BCrypt 哈希）',
    real_name   VARCHAR(50)  DEFAULT NULL COMMENT '真实姓名',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号（脱敏存储）',
    id_card     VARCHAR(32)  DEFAULT NULL COMMENT '身份证号（脱敏存储）',
    user_type   TINYINT      NOT NULL DEFAULT 0 COMMENT '用户类型（0患者/1医生/2管理员）',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '账号状态（0禁用/1正常）',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_phone (phone),
    KEY idx_user_type (user_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 2. 角色表
CREATE TABLE t_role (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    role_code   VARCHAR(50)  NOT NULL COMMENT '角色编码（PATIENT/DOCTOR/ADMIN）',
    role_name   VARCHAR(50)  NOT NULL COMMENT '角色名称',
    description VARCHAR(200) DEFAULT NULL COMMENT '角色描述',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- 3. 权限点表
CREATE TABLE t_permission (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    perm_code   VARCHAR(100) NOT NULL COMMENT '权限编码（如 reg:create）',
    perm_name   VARCHAR(50)  NOT NULL COMMENT '权限名称',
    perm_type   TINYINT      NOT NULL DEFAULT 1 COMMENT '权限类型（1菜单/2按钮/3接口）',
    parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父权限 ID（树形结构）',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_perm_code (perm_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限点表';

-- 4. 用户-角色关联表
CREATE TABLE t_user_role (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT   NOT NULL COMMENT '用户 ID',
    role_id     BIGINT   NOT NULL COMMENT '角色 ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_role (user_id, role_id),
    KEY idx_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-角色关联表';

-- 5. 角色-权限关联表
CREATE TABLE t_role_permission (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    role_id     BIGINT   NOT NULL COMMENT '角色 ID',
    perm_id     BIGINT   NOT NULL COMMENT '权限 ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_perm (role_id, perm_id),
    KEY idx_perm_id (perm_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色-权限关联表';

-- 6. 科室表
CREATE TABLE t_dept (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    dept_name   VARCHAR(50)  NOT NULL COMMENT '科室名称',
    dept_code   VARCHAR(50)  NOT NULL COMMENT '科室编码',
    description VARCHAR(200) DEFAULT NULL COMMENT '科室简介',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态（0停用/1启用）',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dept_name (dept_name),
    UNIQUE KEY uk_dept_code (dept_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='科室表';

-- 7. 医生档案表
CREATE TABLE t_doctor (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id      BIGINT       NOT NULL COMMENT '关联登录账号',
    dept_id      BIGINT       NOT NULL COMMENT '所属科室',
    title        VARCHAR(50)  DEFAULT NULL COMMENT '职称',
    specialty    VARCHAR(200) DEFAULT NULL COMMENT '擅长领域',
    introduction VARCHAR(500) DEFAULT NULL COMMENT '医生简介',
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态（0停诊/1在岗）',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id),
    KEY idx_dept_id (dept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医生档案表';

-- 8. 排班表
CREATE TABLE t_schedule (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    dept_id     BIGINT        NOT NULL COMMENT '所属科室',
    doctor_id   BIGINT        NOT NULL COMMENT '出诊医生',
    work_date   DATE          NOT NULL COMMENT '出诊日期',
    period      TINYINT       NOT NULL DEFAULT 0 COMMENT '时段（0上午/1下午）',
    total_num   INT           NOT NULL COMMENT '号源总数',
    reg_fee     DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '挂号费',
    status      TINYINT       NOT NULL DEFAULT 0 COMMENT '状态（0正常/1停诊/2已结束）',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_doctor_id (doctor_id),
    KEY idx_work_date (work_date),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='排班表';

-- 9. 号源表
CREATE TABLE t_source (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    schedule_id BIGINT   NOT NULL COMMENT '所属排班',
    source_no   INT      NOT NULL COMMENT '号源序号（防超约兜底键）',
    status      TINYINT  NOT NULL DEFAULT 0 COMMENT '状态（0可用/1锁定/2占用）',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_schedule_source (schedule_id, source_no),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='号源表';

-- 10. 挂号单表
CREATE TABLE t_registration (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT        NOT NULL COMMENT '挂号患者',
    schedule_id BIGINT        NOT NULL COMMENT '所属排班',
    source_id   BIGINT        DEFAULT NULL COMMENT '占用号源',
    doctor_id   BIGINT        NOT NULL COMMENT '接诊医生（冗余，便于医生侧查询）',
    order_no    VARCHAR(32)   NOT NULL COMMENT '业务订单号',
    status      TINYINT       NOT NULL DEFAULT 0 COMMENT '状态（0待支付/1待就诊/2已报到/3已完成/4已取消/5停诊取消/6爽约）',
    amount      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '挂号费金额',
    version     INT           NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_id (user_id),
    KEY idx_schedule_id (schedule_id),
    KEY idx_doctor_id (doctor_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='挂号单表';

-- 11. 支付单表
CREATE TABLE t_payment (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    registration_id BIGINT        NOT NULL COMMENT '关联挂号单',
    out_trade_no    VARCHAR(32)   NOT NULL COMMENT '支付幂等键',
    amount          DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '支付金额',
    status          TINYINT       NOT NULL DEFAULT 0 COMMENT '状态（0待支付/1成功/2失败）',
    pay_time        DATETIME      DEFAULT NULL COMMENT '支付完成时间',
    create_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_registration_id (registration_id),
    UNIQUE KEY uk_out_trade_no (out_trade_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='支付单表';

-- 12. 就诊记录表
CREATE TABLE t_visit_record (
    id              BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    registration_id BIGINT   NOT NULL COMMENT '关联挂号单',
    patient_id      BIGINT   NOT NULL COMMENT '就诊患者（冗余，便于查询）',
    doctor_id       BIGINT   NOT NULL COMMENT '接诊医生',
    diagnosis       TEXT     COMMENT '诊断结果',
    prescription    TEXT     COMMENT '处方/医嘱',
    visit_time      DATETIME DEFAULT NULL COMMENT '就诊时间',
    create_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_registration_id (registration_id),
    KEY idx_patient_id (patient_id),
    KEY idx_doctor_id (doctor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='就诊记录表';

-- 13. 站内消息表
CREATE TABLE t_message (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT       NOT NULL COMMENT '接收用户',
    biz_type    TINYINT      NOT NULL DEFAULT 0 COMMENT '业务类型（0就诊提醒/1停诊通知/2支付通知/3系统通知）',
    biz_id      BIGINT       DEFAULT NULL COMMENT '关联业务 ID',
    title       VARCHAR(100) NOT NULL COMMENT '消息标题',
    content     TEXT         COMMENT '消息内容',
    read_flag   TINYINT      NOT NULL DEFAULT 0 COMMENT '已读标记（0未读/1已读）',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_biz_id (biz_id),
    KEY idx_read_flag (read_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内消息表';

-- 14. 日统计表
CREATE TABLE t_stat_daily (
    id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    stat_date     DATE          NOT NULL COMMENT '统计日期',
    dept_id       BIGINT        NOT NULL COMMENT '科室 ID',
    doctor_id     BIGINT        NOT NULL COMMENT '医生 ID',
    reg_count     INT           NOT NULL DEFAULT 0 COMMENT '挂号量',
    cancel_count  INT           NOT NULL DEFAULT 0 COMMENT '取消量',
    no_show_count INT           NOT NULL DEFAULT 0 COMMENT '爽约量',
    income        DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '挂号收入',
    create_time   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_stat_date_doctor (stat_date, doctor_id),
    KEY idx_stat_date (stat_date),
    KEY idx_dept_id (dept_id),
    KEY idx_doctor_id (doctor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='日统计表';
