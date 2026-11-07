package com.hospital.registration.schedule.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 排班实体。
 */
@Data
@TableName("t_schedule")
public class Schedule {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属科室 */
    private Long deptId;

    /** 出诊医生 */
    private Long doctorId;

    /** 出诊日期 */
    private LocalDate workDate;

    /** 时段（0上午/1下午） */
    private Integer period;

    /** 号源总数 */
    private Integer totalNum;

    /** 挂号费 */
    private BigDecimal regFee;

    /** 状态（0正常/1停诊/2已结束） */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
