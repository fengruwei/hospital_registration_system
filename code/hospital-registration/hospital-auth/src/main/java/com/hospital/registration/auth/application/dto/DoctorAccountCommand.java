package com.hospital.registration.auth.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 创建医生登录账号命令。
 */
@Data
public class DoctorAccountCommand {

    @NotBlank(message = "登录账号不能为空")
    @Size(min = 3, max = 50, message = "登录账号长度应为 3-50 个字符")
    @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "登录账号只能包含字母、数字和下划线")
    private String username;

    @NotBlank(message = "初始密码不能为空")
    @Size(min = 6, max = 50, message = "密码长度应为 6-50 个字符")
    private String password;

    @NotBlank(message = "医生姓名不能为空")
    @Size(max = 50, message = "医生姓名不能超过 50 个字符")
    private String realName;

    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;
}
