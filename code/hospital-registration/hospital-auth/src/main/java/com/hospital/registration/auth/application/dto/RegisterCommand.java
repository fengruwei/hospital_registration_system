package com.hospital.registration.auth.application.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 注册命令。
 */
@Data
public class RegisterCommand {

    @NotBlank(message = "用户名不能为空")
    private String username;

    @NotBlank(message = "密码不能为空")
    private String password;

    @NotBlank(message = "真实姓名不能为空")
    private String realName;

    private String phone;
}
