-- 记录挂号单取消原因

ALTER TABLE t_registration
    ADD COLUMN cancel_reason VARCHAR(32) DEFAULT NULL
        COMMENT '取消原因（USER_CANCELLED/PAYMENT_TIMEOUT/DOCTOR_STOPPED）'
        AFTER status;
