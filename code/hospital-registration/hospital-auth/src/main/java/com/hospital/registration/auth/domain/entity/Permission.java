package com.hospital.registration.auth.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 权限点实体。
 */
@Data
@TableName("t_permission")
public class Permission {

    @TableId(type = IdType.AUTO)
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
