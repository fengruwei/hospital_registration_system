package com.hospital.registration.auth.application;

import com.hospital.registration.auth.domain.entity.Permission;
import com.hospital.registration.auth.domain.entity.Role;
import com.hospital.registration.auth.domain.model.CurrentUser;
import com.hospital.registration.auth.domain.model.RbacUserView;
import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.auth.domain.repository.RbacRepository;
import com.hospital.registration.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 管理员 RBAC 配置应用服务。
 */
@Service
@RequiredArgsConstructor
public class RbacApplicationService {

    private static final String ADMIN_ROLE_CODE = "ADMIN";
    private static final String USER_MANAGE_PERMISSION_CODE = "user:manage";

    private final RbacRepository rbacRepository;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 查询角色列表。
     *
     * @return 角色列表
     */
    public List<Role> listRoles() {
        return rbacRepository.listRoles();
    }

    /**
     * 查询权限列表。
     *
     * @return 权限列表
     */
    public List<Permission> listPermissions() {
        return rbacRepository.listPermissions();
    }

    /**
     * 查询用户列表。
     *
     * @param keyword 用户名或姓名关键字
     * @return 用户列表
     */
    public List<RbacUserView> listUsers(String keyword) {
        return rbacRepository.listUsers(
                StringUtils.hasText(keyword) ? keyword.trim() : null);
    }

    /**
     * 查询用户角色 ID。
     *
     * @param userId 用户 ID
     * @return 角色 ID 列表
     */
    public List<Long> listUserRoleIds(Long userId) {
        requireUser(userId);
        return rbacRepository.listRoleIdsByUserId(userId);
    }

    /**
     * 整体替换用户角色。
     *
     * @param userId 用户 ID
     * @param roleIds 角色 ID 列表
     */
    @Transactional
    public void assignUserRoles(Long userId, List<Long> roleIds) {
        requireUser(userId);
        List<Long> normalizedRoleIds = roleIds.stream().distinct().toList();
        if (rbacRepository.countRolesByIds(normalizedRoleIds) != normalizedRoleIds.size()) {
            throw BizException.of(400, "包含不存在的角色");
        }

        CurrentUser currentUser = currentUserProvider.currentUser();
        Long adminRoleId = rbacRepository.findRoleIdByCode(ADMIN_ROLE_CODE);
        if (currentUser != null && currentUser.userId().equals(userId)
                && !normalizedRoleIds.contains(adminRoleId)) {
            throw BizException.of(409, "不能移除当前管理员自己的 ADMIN 角色");
        }
        rbacRepository.replaceUserRoles(userId, normalizedRoleIds);
    }

    /**
     * 查询角色权限 ID。
     *
     * @param roleId 角色 ID
     * @return 权限 ID 列表
     */
    public List<Long> listRolePermissionIds(Long roleId) {
        requireRole(roleId);
        return rbacRepository.listPermissionIdsByRoleId(roleId);
    }

    /**
     * 整体替换角色权限。
     *
     * @param roleId 角色 ID
     * @param permissionIds 权限 ID 列表
     */
    @Transactional
    public void assignRolePermissions(Long roleId, List<Long> permissionIds) {
        requireRole(roleId);
        List<Long> normalizedPermissionIds = permissionIds.stream().distinct().toList();
        if (!normalizedPermissionIds.isEmpty()
                && rbacRepository.countPermissionsByIds(normalizedPermissionIds)
                != normalizedPermissionIds.size()) {
            throw BizException.of(400, "包含不存在的权限");
        }
        Long adminRoleId = rbacRepository.findRoleIdByCode(ADMIN_ROLE_CODE);
        Long userManagePermissionId =
                rbacRepository.findPermissionIdByCode(USER_MANAGE_PERMISSION_CODE);
        if (roleId.equals(adminRoleId)
                && (userManagePermissionId == null
                || !normalizedPermissionIds.contains(userManagePermissionId))) {
            throw BizException.of(409, "不能移除 ADMIN 角色的用户管理权限");
        }
        rbacRepository.replaceRolePermissions(roleId, normalizedPermissionIds);
    }

    private void requireUser(Long userId) {
        if (userId == null || rbacRepository.countUsersByIds(List.of(userId)) != 1) {
            throw BizException.of(404, "用户不存在");
        }
    }

    private void requireRole(Long roleId) {
        if (roleId == null || rbacRepository.countRolesByIds(List.of(roleId)) != 1) {
            throw BizException.of(404, "角色不存在");
        }
    }
}
