package com.hospital.registration.schedule.domain.model;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 管理员排班列表视图。
 */
@Data
public class ScheduleAdminView {

    private Long id;

    private Long deptId;

    private String deptName;

    private Long doctorId;

    private String doctorName;

    private LocalDate workDate;

    private Integer period;

    private Integer totalNum;

    private BigDecimal regFee;

    private Integer status;

    private LocalDateTime createTime;
}
