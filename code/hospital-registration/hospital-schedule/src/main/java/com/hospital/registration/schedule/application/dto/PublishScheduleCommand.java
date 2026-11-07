package com.hospital.registration.schedule.application.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 发布排班命令。
 */
@Data
public class PublishScheduleCommand {

    @NotNull(message = "科室不能为空")
    private Long deptId;

    @NotNull(message = "医生不能为空")
    private Long doctorId;

    @NotNull(message = "出诊日期不能为空")
    private LocalDate workDate;

    /** 时段（0上午/1下午） */
    private Integer period = 0;

    @NotNull(message = "号源总数不能为空")
    private Integer totalNum;

    private BigDecimal regFee = BigDecimal.ZERO;
}
