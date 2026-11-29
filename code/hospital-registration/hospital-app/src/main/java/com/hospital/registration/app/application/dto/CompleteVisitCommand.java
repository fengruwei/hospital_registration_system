package com.hospital.registration.app.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 完成就诊并归档记录命令。
 */
@Data
public class CompleteVisitCommand {

    @NotNull(message = "挂号单不能为空")
    private Long registrationId;

    @NotBlank(message = "诊断结果不能为空")
    @Size(max = 5000, message = "诊断结果不能超过 5000 个字符")
    private String diagnosis;

    @Size(max = 5000, message = "处方或医嘱不能超过 5000 个字符")
    private String prescription;
}
