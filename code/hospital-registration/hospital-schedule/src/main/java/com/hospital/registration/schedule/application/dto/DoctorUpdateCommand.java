package com.hospital.registration.schedule.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 修改医生命令。
 */
@Data
public class DoctorUpdateCommand {

    /** 为空表示不修改密码 */
    @Size(min = 6, max = 50, message = "密码长度应为 6-50 个字符")
    private String password;

    @NotBlank(message = "医生姓名不能为空")
    @Size(max = 50, message = "医生姓名不能超过 50 个字符")
    private String realName;

    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    @NotNull(message = "所属科室不能为空")
    private Long deptId;

    @Size(max = 50, message = "职称不能超过 50 个字符")
    private String title;

    @Size(max = 200, message = "擅长领域不能超过 200 个字符")
    private String specialty;

    @Size(max = 500, message = "医生简介不能超过 500 个字符")
    private String introduction;

    @NotNull(message = "医生状态不能为空")
    @Min(value = 0, message = "医生状态非法")
    @Max(value = 1, message = "医生状态非法")
    private Integer status;
}
