-- =====================================================
-- V3__message_campaign.sql
-- 管理员公告：草稿、发布、撤回
-- =====================================================

CREATE TABLE t_message_campaign (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title          VARCHAR(100) NOT NULL COMMENT '公告标题',
    content        TEXT         NOT NULL COMMENT '公告内容',
    target_type    TINYINT      NOT NULL DEFAULT 0 COMMENT '目标类型（0全部患者/1指定患者）',
    target_user_id BIGINT       DEFAULT NULL COMMENT '指定患者用户 ID',
    status         TINYINT      NOT NULL DEFAULT 0 COMMENT '状态（0草稿/1已发布/2已撤回）',
    sender_id      BIGINT       NOT NULL COMMENT '发布管理员 ID',
    publish_time   DATETIME     DEFAULT NULL COMMENT '发布时间',
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_campaign_status (status),
    KEY idx_campaign_target_user (target_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员公告表';

INSERT INTO t_permission (perm_code, perm_name, perm_type, parent_id)
VALUES ('message:manage', '消息管理', 3, 0);

INSERT INTO t_role_permission (role_id, perm_id)
VALUES (3, (SELECT id FROM t_permission WHERE perm_code = 'message:manage'));
