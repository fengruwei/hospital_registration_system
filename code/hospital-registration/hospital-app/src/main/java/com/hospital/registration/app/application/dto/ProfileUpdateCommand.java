package com.hospital.registration.app.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 当前用户个人信息修改命令。
 */
@Data
public class ProfileUpdateCommand {

    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "姓名不能超过 50 个字符")
    private String realName;

    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    @Pattern(regexp = "^$|^\\d{15}$|^\\d{17}[\\dXx]$", message = "身份证号格式不正确")
    private String idCard;

    @Size(max = 50, message = "职称不能超过 50 个字符")
    private String title;

    @Size(max = 200, message = "擅长领域不能超过 200 个字符")
    private String specialty;

    @Size(max = 500, message = "医生简介不能超过 500 个字符")
    private String introduction;
}
