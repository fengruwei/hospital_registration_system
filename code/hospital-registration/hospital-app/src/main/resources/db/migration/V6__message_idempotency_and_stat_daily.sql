-- 消息业务幂等键与统计日汇总字段

ALTER TABLE t_message
    ADD UNIQUE KEY uk_message_business (user_id, biz_type, biz_id);

ALTER TABLE t_stat_daily
    ADD COLUMN visit_count INT NOT NULL DEFAULT 0
        COMMENT '接诊量（已报到+已完成）' AFTER reg_count;

ALTER TABLE t_stat_daily
    DROP INDEX uk_stat_date_doctor,
    ADD UNIQUE KEY uk_stat_date_dept_doctor (stat_date, dept_id, doctor_id);
