package com.hospital.registration.registration.application.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

/**
 * 创建挂号命令。
 */
@Data
public class CreateRegistrationCommand {

    /** 患者 ID（由 controller 从登录上下文注入，不参与参数校验） */
    private Long userId;

    @NotNull(message = "排班不能为空")
    @Positive(message = "排班 ID 必须为正数")
    private Long scheduleId;

    /** 客户端幂等键（由 Idempotency-Key 请求头注入） */
    private String idempotencyKey;
}
