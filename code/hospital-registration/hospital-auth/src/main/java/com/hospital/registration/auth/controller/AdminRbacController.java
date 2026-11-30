package com.hospital.registration.auth.controller;

import com.hospital.registration.auth.application.RbacApplicationService;
import com.hospital.registration.auth.application.dto.PermissionAssignmentCommand;
import com.hospital.registration.auth.application.dto.RoleAssignmentCommand;
import com.hospital.registration.auth.domain.entity.Permission;
import com.hospital.registration.auth.domain.entity.Role;
import com.hospital.registration.auth.domain.model.RbacUserView;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.audit.AuditLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理员 RBAC 配置接口。
 */
@Tag(name = "管理员 RBAC", description = "角色、权限和分配关系")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminRbacController {

    private final RbacApplicationService rbacApplicationService;

    @Operation(summary = "查询角色列表")
    @GetMapping("/roles")
    public Result<List<Role>> listRoles() {
        return Result.success(rbacApplicationService.listRoles());
    }

    @Operation(summary = "查询权限列表")
    @GetMapping("/permissions")
    public Result<List<Permission>> listPermissions() {
        return Result.success(rbacApplicationService.listPermissions());
    }

    @Operation(summary = "查询用户列表")
    @GetMapping("/users")
    public Result<List<RbacUserView>> listUsers(
            @RequestParam(required = false) String keyword) {
        return Result.success(rbacApplicationService.listUsers(keyword));
    }

    @Operation(summary = "查询用户角色 ID")
    @GetMapping("/users/{userId}/roles")
    public Result<List<Long>> listUserRoles(@PathVariable Long userId) {
        return Result.success(rbacApplicationService.listUserRoleIds(userId));
    }

    @Operation(summary = "整体替换用户角色")
    @AuditLog(module = "RBAC", action = "分配用户角色")
    @PutMapping("/users/{userId}/roles")
    public Result<Void> assignUserRoles(@PathVariable Long userId,
                                        @Valid @RequestBody RoleAssignmentCommand command) {
        rbacApplicationService.assignUserRoles(userId, command.getRoleIds());
        return Result.success();
    }

    @Operation(summary = "查询角色权限 ID")
    @GetMapping("/roles/{roleId}/permissions")
    public Result<List<Long>> listRolePermissions(@PathVariable Long roleId) {
        return Result.success(rbacApplicationService.listRolePermissionIds(roleId));
    }

    @Operation(summary = "整体替换角色权限")
    @AuditLog(module = "RBAC", action = "分配角色权限")
    @PutMapping("/roles/{roleId}/permissions")
    public Result<Void> assignRolePermissions(
            @PathVariable Long roleId,
            @Valid @RequestBody PermissionAssignmentCommand command) {
        rbacApplicationService.assignRolePermissions(roleId, command.getPermissionIds());
        return Result.success();
    }
}
