package com.hospital.registration.auth.application.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 申请密码重置命令。
 */
@Data
public class PasswordResetRequestCommand {

    @NotBlank(message = "账号不能为空")
    private String username;
}
