package com.hospital.registration.schedule.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 修改排班命令。
 */
@Data
public class ScheduleUpdateCommand {

    @NotNull(message = "科室不能为空")
    private Long deptId;

    @NotNull(message = "医生不能为空")
    private Long doctorId;

    @NotNull(message = "出诊日期不能为空")
    private LocalDate workDate;

    @NotNull(message = "出诊时段不能为空")
    @Min(value = 0, message = "出诊时段非法")
    @Max(value = 1, message = "出诊时段非法")
    private Integer period;

    @NotNull(message = "号源数不能为空")
    @Min(value = 1, message = "号源数至少为 1")
    @Max(value = 100, message = "号源数不能超过 100")
    private Integer totalNum;

    @NotNull(message = "挂号费不能为空")
    @DecimalMin(value = "0", message = "挂号费不能小于 0")
    private BigDecimal regFee;
}
