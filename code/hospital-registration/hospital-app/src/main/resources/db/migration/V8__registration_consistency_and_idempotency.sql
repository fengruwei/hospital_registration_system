-- 挂号单幂等、同排班防重、支付退款与号源状态闭环

ALTER TABLE t_source
    MODIFY COLUMN status TINYINT NOT NULL DEFAULT 0
        COMMENT '状态（0可用/1锁定/2占用/3失效）';

ALTER TABLE t_payment
    MODIFY COLUMN status TINYINT NOT NULL DEFAULT 0
        COMMENT '状态（0待支付/1成功/2失败/3已关闭/4已退款）',
    ADD COLUMN refund_time DATETIME DEFAULT NULL COMMENT '模拟退款完成时间' AFTER pay_time;

ALTER TABLE t_registration
    ADD COLUMN idempotency_key VARCHAR(64) DEFAULT NULL
        COMMENT '预约请求幂等键' AFTER order_no,
    ADD COLUMN active_schedule_key VARCHAR(64)
        GENERATED ALWAYS AS (
            CASE
                WHEN status IN (0, 1, 2)
                    THEN CONCAT(user_id, ':', schedule_id)
                ELSE NULL
            END
        ) STORED COMMENT '同一患者同一排班有效预约唯一键',
    ADD UNIQUE KEY uk_user_idempotency (user_id, idempotency_key),
    ADD UNIQUE KEY uk_user_active_schedule (active_schedule_key);

-- 修复历史数据：已支付但号源仍为锁定态的记录迁移到占用态。
UPDATE t_source s
JOIN t_registration r ON r.source_id = s.id
SET s.status = 2
WHERE r.status IN (1, 2, 3) AND s.status = 1;
