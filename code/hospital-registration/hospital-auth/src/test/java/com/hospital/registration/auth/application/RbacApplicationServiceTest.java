package com.hospital.registration.auth.application;

import com.hospital.registration.auth.domain.model.CurrentUser;
import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.auth.domain.repository.RbacRepository;
import com.hospital.registration.common.exception.BizException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * RBAC 配置应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class RbacApplicationServiceTest {

    @Mock
    private RbacRepository rbacRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private RbacApplicationService service;

    @Test
    @DisplayName("整体替换用户角色")
    void assignUserRoles_success() {
        when(rbacRepository.countUsersByIds(List.of(4L))).thenReturn(1);
        when(rbacRepository.countRolesByIds(List.of(1L, 2L))).thenReturn(2);
        when(rbacRepository.findRoleIdByCode("ADMIN")).thenReturn(3L);
        when(currentUserProvider.currentUser())
                .thenReturn(new CurrentUser(9L, List.of("ADMIN"), null));

        service.assignUserRoles(4L, List.of(1L, 2L, 1L));

        verify(rbacRepository).replaceUserRoles(4L, List.of(1L, 2L));
    }

    @Test
    @DisplayName("不能移除当前管理员自己的 ADMIN 角色")
    void assignUserRoles_blocksSelfAdminRemoval() {
        when(rbacRepository.countUsersByIds(List.of(1L))).thenReturn(1);
        when(rbacRepository.countRolesByIds(List.of(1L))).thenReturn(1);
        when(rbacRepository.findRoleIdByCode("ADMIN")).thenReturn(3L);
        when(currentUserProvider.currentUser())
                .thenReturn(new CurrentUser(1L, List.of("ADMIN"), null));

        assertThrows(BizException.class,
                () -> service.assignUserRoles(1L, List.of(1L)));

        verify(rbacRepository, never()).replaceUserRoles(1L, List.of(1L));
    }

    @Test
    @DisplayName("角色权限允许清空")
    void assignRolePermissions_allowsEmptyList() {
        when(rbacRepository.countRolesByIds(List.of(2L))).thenReturn(1);

        service.assignRolePermissions(2L, List.of());

        verify(rbacRepository).replaceRolePermissions(2L, List.of());
    }

    @Test
    @DisplayName("包含不存在的权限时拒绝")
    void assignRolePermissions_rejectsUnknownPermission() {
        when(rbacRepository.countRolesByIds(List.of(2L))).thenReturn(1);
        when(rbacRepository.countPermissionsByIds(List.of(99L))).thenReturn(0);

        BizException exception = assertThrows(BizException.class,
                () -> service.assignRolePermissions(2L, List.of(99L)));

        assertEquals(400, exception.getCode());
    }

    @Test
    @DisplayName("不能移除 ADMIN 角色的用户管理权限，避免无人可维护 RBAC")
    void assignRolePermissions_blocksAdminUserManageRemoval() {
        when(rbacRepository.countRolesByIds(List.of(3L))).thenReturn(1);
        when(rbacRepository.countPermissionsByIds(List.of(1L))).thenReturn(1);
        when(rbacRepository.findRoleIdByCode("ADMIN")).thenReturn(3L);
        when(rbacRepository.findPermissionIdByCode("user:manage")).thenReturn(2L);

        BizException exception = assertThrows(BizException.class,
                () -> service.assignRolePermissions(3L, List.of(1L)));

        assertEquals(409, exception.getCode());
        verify(rbacRepository, never()).replaceRolePermissions(3L, List.of(1L));
    }
}
