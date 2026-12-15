-- 异步消息通知失败补偿表

CREATE TABLE t_message_delivery_failure (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    event_type    VARCHAR(64)  NOT NULL COMMENT '事件类型',
    payload       TEXT         NOT NULL COMMENT '事件 JSON 载荷',
    retry_count   INT          NOT NULL DEFAULT 0 COMMENT '已重试次数',
    status        TINYINT      NOT NULL DEFAULT 0 COMMENT '状态（0待重试/1成功/2终止）',
    next_retry_at DATETIME     NOT NULL COMMENT '下次重试时间',
    last_error    VARCHAR(1000) DEFAULT NULL COMMENT '最近一次失败原因',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_delivery_due (status, next_retry_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息投递失败补偿表';
