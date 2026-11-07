-- =====================================================
-- V2__seed_data.sql
-- 医院挂号管理系统 · 种子数据（可重复执行的测试数据）
-- 密码统一为 123456（BCrypt 哈希）
-- =====================================================

-- 角色
INSERT INTO t_role (id, role_code, role_name, description) VALUES
    (1, 'PATIENT', '患者', '普通患者，可挂号、查就诊记录'),
    (2, 'DOCTOR', '医生', '医生，可接诊、查排班与挂号'),
    (3, 'ADMIN', '管理员', '系统管理员，全量权限');

-- 权限点
INSERT INTO t_permission (id, perm_code, perm_name, perm_type, parent_id) VALUES
    (1, 'user:view', '用户查看', 3, 0),
    (2, 'user:manage', '用户管理', 3, 0),
    (3, 'schedule:manage', '排班管理', 3, 0),
    (4, 'source:query', '号源查询', 3, 0),
    (5, 'reg:create', '挂号创建', 3, 0),
    (6, 'reg:cancel', '挂号取消', 3, 0),
    (7, 'visit:record', '就诊登记', 3, 0),
    (8, 'message:view', '消息查看', 3, 0),
    (9, 'stat:view', '统计查看', 3, 0);

-- 用户（密码均为 123456 的 BCrypt 哈希）
INSERT INTO t_user (id, username, password, real_name, phone, id_card, user_type, status) VALUES
    (1, 'admin', '$2a$10$rvDTpspt1SoW8anBueLUGOFf9P5LSPHAAJ/Y2zHu6UdQLSJJSf2Q2', '系统管理员', '13800000001', NULL, 2, 1),
    (2, 'doctor_li', '$2a$10$rvDTpspt1SoW8anBueLUGOFf9P5LSPHAAJ/Y2zHu6UdQLSJJSf2Q2', '李医生', '13800000002', NULL, 1, 1),
    (3, 'doctor_wang', '$2a$10$rvDTpspt1SoW8anBueLUGOFf9P5LSPHAAJ/Y2zHu6UdQLSJJSf2Q2', '王医生', '13800000003', NULL, 1, 1),
    (4, 'patient_zhang', '$2a$10$rvDTpspt1SoW8anBueLUGOFf9P5LSPHAAJ/Y2zHu6UdQLSJJSf2Q2', '张患者', '13800000004', NULL, 0, 1),
    (5, 'patient_chen', '$2a$10$rvDTpspt1SoW8anBueLUGOFf9P5LSPHAAJ/Y2zHu6UdQLSJJSf2Q2', '陈患者', '13800000005', NULL, 0, 1);

-- 用户-角色关联
INSERT INTO t_user_role (user_id, role_id) VALUES
    (1, 3),
    (2, 2),
    (3, 2),
    (4, 1),
    (5, 1);

-- 角色-权限关联（管理员全量，医生/患者按需）
INSERT INTO t_role_permission (role_id, perm_id) VALUES
    (3, 1), (3, 2), (3, 3), (3, 4), (3, 5), (3, 6), (3, 7), (3, 8), (3, 9),
    (2, 1), (2, 3), (2, 4), (2, 7), (2, 8),
    (1, 4), (1, 5), (1, 6), (1, 7), (1, 8);

-- 科室
INSERT INTO t_dept (id, dept_name, dept_code, description, status) VALUES
    (1, '内科', 'INTERNAL', '内科综合门诊', 1),
    (2, '外科', 'SURGERY', '外科综合门诊', 1),
    (3, '儿科', 'PEDIATRICS', '儿科门诊', 1);

-- 医生档案
INSERT INTO t_doctor (id, user_id, dept_id, title, specialty, introduction, status) VALUES
    (1, 2, 1, '主任医师', '心脑血管疾病', '从事内科临床 20 年', 1),
    (2, 3, 2, '副主任医师', '普外科', '从事外科临床 15 年', 1);

-- 排班（未来 7 天，上午下午各一，每个排班 10 个号源）
INSERT INTO t_schedule (id, dept_id, doctor_id, work_date, period, total_num, reg_fee, status) VALUES
    (1, 1, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), 0, 10, 20.00, 0),
    (2, 1, 1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), 1, 10, 20.00, 0),
    (3, 2, 2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), 0, 10, 30.00, 0),
    (4, 1, 1, DATE_ADD(CURDATE(), INTERVAL 2 DAY), 0, 10, 20.00, 0),
    (5, 2, 2, DATE_ADD(CURDATE(), INTERVAL 2 DAY), 0, 10, 30.00, 0);

-- 号源（每个排班生成 10 个号源）
INSERT INTO t_source (schedule_id, source_no, status) VALUES
    (1, 1, 0), (1, 2, 0), (1, 3, 0), (1, 4, 0), (1, 5, 0),
    (1, 6, 0), (1, 7, 0), (1, 8, 0), (1, 9, 0), (1, 10, 0),
    (2, 1, 0), (2, 2, 0), (2, 3, 0), (2, 4, 0), (2, 5, 0),
    (2, 6, 0), (2, 7, 0), (2, 8, 0), (2, 9, 0), (2, 10, 0),
    (3, 1, 0), (3, 2, 0), (3, 3, 0), (3, 4, 0), (3, 5, 0),
    (3, 6, 0), (3, 7, 0), (3, 8, 0), (3, 9, 0), (3, 10, 0),
    (4, 1, 0), (4, 2, 0), (4, 3, 0), (4, 4, 0), (4, 5, 0),
    (4, 6, 0), (4, 7, 0), (4, 8, 0), (4, 9, 0), (4, 10, 0),
    (5, 1, 0), (5, 2, 0), (5, 3, 0), (5, 4, 0), (5, 5, 0),
    (5, 6, 0), (5, 7, 0), (5, 8, 0), (5, 9, 0), (5, 10, 0);
