package com.hospital.registration.schedule.application.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 发布排班命令。
 */
@Data
public class PublishScheduleCommand {

    @NotNull(message = "科室不能为空")
    @Positive(message = "科室 ID 必须为正数")
    private Long deptId;

    @NotNull(message = "医生不能为空")
    @Positive(message = "医生 ID 必须为正数")
    private Long doctorId;

    @NotNull(message = "出诊日期不能为空")
    @FutureOrPresent(message = "出诊日期不能早于今天")
    private LocalDate workDate;

    /** 时段（0上午/1下午） */
    @NotNull(message = "出诊时段不能为空")
    @Min(value = 0, message = "出诊时段非法")
    @Max(value = 1, message = "出诊时段非法")
    private Integer period = 0;

    @NotNull(message = "号源总数不能为空")
    @Min(value = 1, message = "号源数至少为 1")
    @Max(value = 100, message = "号源数不能超过 100")
    private Integer totalNum;

    @NotNull(message = "挂号费不能为空")
    @DecimalMin(value = "0.00", message = "挂号费不能小于 0")
    @Digits(integer = 8, fraction = 2, message = "挂号费最多 8 位整数、2 位小数")
    private BigDecimal regFee = BigDecimal.ZERO;
}
