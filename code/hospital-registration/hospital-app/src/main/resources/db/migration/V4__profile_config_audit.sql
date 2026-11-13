-- 个人信息、系统参数与操作日志

CREATE TABLE t_system_config (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    config_key   VARCHAR(100) NOT NULL COMMENT '参数键',
    config_name  VARCHAR(100) NOT NULL COMMENT '参数名称',
    config_value VARCHAR(255) NOT NULL COMMENT '参数值',
    value_type   VARCHAR(20)  NOT NULL COMMENT '值类型：STRING/INTEGER/DECIMAL/BOOLEAN',
    description  VARCHAR(500) DEFAULT NULL COMMENT '参数说明',
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统参数表';

CREATE TABLE t_operation_log (
    id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    operator_id    BIGINT        DEFAULT NULL COMMENT '操作人用户 ID',
    operator_name  VARCHAR(100)  DEFAULT NULL COMMENT '操作人姓名或账号',
    role_codes     VARCHAR(200)  DEFAULT NULL COMMENT '操作时角色编码',
    module_name    VARCHAR(50)   NOT NULL COMMENT '业务模块',
    action_name    VARCHAR(100)  NOT NULL COMMENT '操作名称',
    http_method    VARCHAR(10)   DEFAULT NULL COMMENT 'HTTP 方法',
    request_uri    VARCHAR(500)  DEFAULT NULL COMMENT '请求地址',
    request_params TEXT          COMMENT '脱敏后的请求参数',
    ip             VARCHAR(64)   DEFAULT NULL COMMENT '客户端 IP',
    success        TINYINT       NOT NULL DEFAULT 0 COMMENT '是否成功：0 否，1 是',
    error_message  VARCHAR(1000) DEFAULT NULL COMMENT '失败原因',
    duration_ms    BIGINT        NOT NULL DEFAULT 0 COMMENT '执行耗时（毫秒）',
    create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_operation_operator (operator_id),
    KEY idx_operation_module (module_name),
    KEY idx_operation_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

INSERT INTO t_system_config
    (config_key, config_name, config_value, value_type, description)
VALUES
    ('schedule.default-total-num', '排班默认号源数', '20', 'INTEGER', '发布和修改排班时的默认号源数'),
    ('schedule.default-reg-fee', '排班默认挂号费', '20.00', 'DECIMAL', '发布和修改排班时的默认挂号费'),
    ('registration.payment-timeout-minutes', '待支付订单超时时间', '15', 'INTEGER', '待支付挂号单超过该分钟数后自动关闭'),
    ('registration.reminder-enabled', '就诊提醒开关', 'true', 'BOOLEAN', '是否启用就诊前一日站内提醒');

INSERT INTO t_permission (perm_code, perm_name, perm_type, parent_id)
VALUES
    ('config:manage', '系统参数配置', 3, 0),
    ('audit:view', '操作日志查询', 3, 0)
ON DUPLICATE KEY UPDATE perm_name = VALUES(perm_name);

INSERT INTO t_role_permission (role_id, perm_id)
SELECT 3, id
FROM t_permission
WHERE perm_code IN ('config:manage', 'audit:view')
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);
