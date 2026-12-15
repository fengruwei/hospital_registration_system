-- 支付回调独立权限点

INSERT INTO t_permission (perm_code, perm_name, perm_type, parent_id)
VALUES ('payment:callback', '支付结果回调', 3, 0)
ON DUPLICATE KEY UPDATE perm_name = VALUES(perm_name);

INSERT IGNORE INTO t_role_permission (role_id, perm_id)
SELECT r.id, p.id
FROM t_role r
JOIN t_permission p ON p.perm_code = 'payment:callback'
WHERE r.role_code = 'ADMIN';
