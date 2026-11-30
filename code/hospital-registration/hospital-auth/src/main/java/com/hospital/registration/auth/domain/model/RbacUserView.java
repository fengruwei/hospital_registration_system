package com.hospital.registration.auth.domain.model;

import lombok.Data;

/**
 * 管理员 RBAC 用户视图。
 */
@Data
public class RbacUserView {

    private Long id;

    private String username;

    private String realName;

    private Integer userType;

    private Integer status;
}
