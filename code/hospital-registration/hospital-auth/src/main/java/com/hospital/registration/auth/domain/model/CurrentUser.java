package com.hospital.registration.auth.domain.model;

import java.util.List;

/**
 * 当前登录用户的领域身份信息。
 *
 * @param userId 用户 ID
 * @param roles 角色编码
 * @param doctorId 医生档案 ID
 */
public record CurrentUser(Long userId, List<String> roles, Long doctorId) {

    /**
     * 判断是否拥有指定角色。
     *
     * @param roleCode 角色编码
     * @return 是否拥有角色
     */
    public boolean hasRole(String roleCode) {
        return roles != null && roles.contains(roleCode);
    }
}
