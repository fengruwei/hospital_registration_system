package com.hospital.registration.auth.domain.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 权限点实体。
 */
@Data
public class Permission {

    private Long id;

    /** 权限编码（如 reg:create） */
    private String permCode;

    /** 权限名称 */
    private String permName;

    /** 权限类型（1菜单/2按钮/3接口） */
    private Integer permType;

    /** 父权限 ID（树形结构） */
    private Long parentId;

    private LocalDateTime createTime;
}
