package com.hospital.registration.schedule.application.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 科室新增/修改命令。
 */
@Data
public class DeptCommand {

    @NotBlank(message = "科室名称不能为空")
    @Size(max = 50, message = "科室名称不能超过 50 个字符")
    private String deptName;

    @NotBlank(message = "科室编码不能为空")
    @Size(max = 50, message = "科室编码不能超过 50 个字符")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "科室编码只能包含字母、数字、下划线和短横线")
    private String deptCode;

    @Size(max = 200, message = "科室简介不能超过 200 个字符")
    private String description;

    @Min(value = 0, message = "科室状态非法")
    @Max(value = 1, message = "科室状态非法")
    private Integer status = 1;
}
