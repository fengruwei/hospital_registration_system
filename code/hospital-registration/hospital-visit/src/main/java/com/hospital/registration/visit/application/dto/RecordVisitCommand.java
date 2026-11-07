package com.hospital.registration.visit.application.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 就诊登记命令。
 */
@Data
public class RecordVisitCommand {

    @NotNull(message = "挂号单不能为空")
    private Long registrationId;

    @NotNull(message = "患者不能为空")
    private Long patientId;

    @NotNull(message = "医生不能为空")
    private Long doctorId;

    /** 诊断结果 */
    private String diagnosis;

    /** 处方/医嘱 */
    private String prescription;
}
