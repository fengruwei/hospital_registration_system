package com.hospital.registration.auth.application.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 系统参数修改命令。
 */
@Data
public class SystemConfigUpdateCommand {

    @NotNull(message = "参数值不能为空")
    @Size(max = 255, message = "参数值不能超过 255 个字符")
    private String configValue;
}
