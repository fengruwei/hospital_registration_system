package com.hospital.registration.auth.application.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 用户角色分配命令。
 */
@Data
public class RoleAssignmentCommand {

    @NotEmpty(message = "至少选择一个角色")
    private List<@NotNull(message = "角色 ID 不能为空") Long> roleIds;
}
