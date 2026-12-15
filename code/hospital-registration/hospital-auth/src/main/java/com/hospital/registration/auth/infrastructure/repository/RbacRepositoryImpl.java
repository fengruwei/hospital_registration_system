package com.hospital.registration.auth.infrastructure.repository;

import com.hospital.registration.auth.domain.entity.Permission;
import com.hospital.registration.auth.domain.entity.Role;
import com.hospital.registration.auth.domain.model.RbacUserView;
import com.hospital.registration.auth.domain.repository.RbacRepository;
import com.hospital.registration.auth.infrastructure.mapper.RbacMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * RBAC 配置仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class RbacRepositoryImpl implements RbacRepository {

    private final RbacMapper rbacMapper;

    @Override
    public List<Role> listRoles() {
        return rbacMapper.selectRoles();
    }

    @Override
    public List<Permission> listPermissions() {
        return rbacMapper.selectPermissions();
    }

    @Override
    public List<RbacUserView> listUsers(String keyword) {
        return rbacMapper.selectUsers(keyword);
    }

    @Override
    public List<Long> listRoleIdsByUserId(Long userId) {
        return rbacMapper.selectRoleIdsByUserId(userId);
    }

    @Override
    public List<Long> listPermissionIdsByRoleId(Long roleId) {
        return rbacMapper.selectPermissionIdsByRoleId(roleId);
    }

    @Override
    public Long findRoleIdByCode(String roleCode) {
        return rbacMapper.selectRoleIdByCode(roleCode);
    }

    @Override
    public Long findPermissionIdByCode(String permissionCode) {
        return rbacMapper.selectPermissionIdByCode(permissionCode);
    }

    @Override
    public int countUsersByIds(List<Long> userIds) {
        return rbacMapper.countUsersByIds(userIds);
    }

    @Override
    public int countRolesByIds(List<Long> roleIds) {
        return rbacMapper.countRolesByIds(roleIds);
    }

    @Override
    public int countPermissionsByIds(List<Long> permissionIds) {
        return rbacMapper.countPermissionsByIds(permissionIds);
    }

    @Override
    public void replaceUserRoles(Long userId, List<Long> roleIds) {
        rbacMapper.deleteUserRoles(userId);
        rbacMapper.insertUserRoles(userId, roleIds);
    }

    @Override
    public void replaceRolePermissions(Long roleId, List<Long> permissionIds) {
        rbacMapper.deleteRolePermissions(roleId);
        if (!permissionIds.isEmpty()) {
            rbacMapper.insertRolePermissions(roleId, permissionIds);
        }
    }
}
