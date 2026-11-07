package com.hospital.registration.auth.domain.repository;

import java.util.List;

/**
 * 角色/权限查询仓储接口（只读，供鉴权使用）。
 */
public interface RolePermissionRepository {

    /** 查询用户拥有的角色编码列表 */
    List<String> findRoleCodesByUserId(Long userId);

    /** 查询用户拥有的权限编码列表 */
    List<String> findPermCodesByUserId(Long userId);
}
