package com.hospital.registration.auth.infrastructure.security;

import lombok.Data;

import java.util.List;

/**
 * 当前登录用户信息（从 JWT 解析后放入线程上下文）。
 */
@Data
public class LoginUser {

    private Long userId;

    private String username;

    private Integer userType;

    /** 角色编码列表 */
    private List<String> roles;

    /** 权限编码列表 */
    private List<String> permissions;

    /** 医生档案 ID（医生角色时有效，用于行级过滤） */
    private Long doctorId;

    /** 判断是否为管理员 */
    public boolean isAdmin() {
        return roles != null && roles.contains("ADMIN");
    }

    /** 判断是否为医生 */
    public boolean isDoctor() {
        return roles != null && roles.contains("DOCTOR");
    }

    /** 判断是否为患者 */
    public boolean isPatient() {
        return roles != null && roles.contains("PATIENT");
    }
}
