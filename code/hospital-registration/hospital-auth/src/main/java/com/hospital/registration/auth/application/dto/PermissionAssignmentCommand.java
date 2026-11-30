package com.hospital.registration.auth.application.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 角色权限分配命令。
 */
@Data
public class PermissionAssignmentCommand {

    @NotNull(message = "权限 ID 列表不能为空")
    private List<@NotNull(message = "权限 ID 不能为空") Long> permissionIds;
}
