package com.hospital.registration.auth.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新医生登录账号命令。
 */
@Data
public class DoctorAccountUpdateCommand {

    @NotBlank(message = "医生姓名不能为空")
    @Size(max = 50, message = "医生姓名不能超过 50 个字符")
    private String realName;

    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    /** 为空表示不修改密码 */
    @Size(min = 6, max = 50, message = "密码长度应为 6-50 个字符")
    private String password;

    @NotNull(message = "账号状态不能为空")
    @Min(value = 0, message = "账号状态非法")
    @Max(value = 1, message = "账号状态非法")
    private Integer status;
}
