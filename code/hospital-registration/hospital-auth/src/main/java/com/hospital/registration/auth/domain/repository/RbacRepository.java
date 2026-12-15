package com.hospital.registration.auth.domain.repository;

import com.hospital.registration.auth.domain.entity.Permission;
import com.hospital.registration.auth.domain.entity.Role;
import com.hospital.registration.auth.domain.model.RbacUserView;

import java.util.List;

/**
 * RBAC 配置仓储。
 */
public interface RbacRepository {

    List<Role> listRoles();

    List<Permission> listPermissions();

    List<RbacUserView> listUsers(String keyword);

    List<Long> listRoleIdsByUserId(Long userId);

    List<Long> listPermissionIdsByRoleId(Long roleId);

    Long findRoleIdByCode(String roleCode);

    Long findPermissionIdByCode(String permissionCode);

    int countUsersByIds(List<Long> userIds);

    int countRolesByIds(List<Long> roleIds);

    int countPermissionsByIds(List<Long> permissionIds);

    void replaceUserRoles(Long userId, List<Long> roleIds);

    void replaceRolePermissions(Long roleId, List<Long> permissionIds);
}
