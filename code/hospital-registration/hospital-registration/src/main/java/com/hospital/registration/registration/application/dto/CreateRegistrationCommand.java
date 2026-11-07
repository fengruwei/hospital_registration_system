package com.hospital.registration.registration.application.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建挂号命令。
 */
@Data
public class CreateRegistrationCommand {

    /** 患者 ID（由 controller 从登录上下文注入，不参与参数校验） */
    private Long userId;

    @NotNull(message = "排班不能为空")
    private Long scheduleId;
}
