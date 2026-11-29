package com.hospital.registration.statistics.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 日统计实体。
 */
@Data
@TableName("t_stat_daily")
public class StatDaily {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 统计日期 */
    private LocalDate statDate;

    /** 科室 ID */
    private Long deptId;

    /** 医生 ID */
    private Long doctorId;

    /** 挂号量 */
    private Integer regCount;

    /** 接诊量（已报到+已完成） */
    private Integer visitCount;

    /** 取消量 */
    private Integer cancelCount;

    /** 爽约量 */
    private Integer noShowCount;

    /** 挂号收入 */
    private BigDecimal income;

    private LocalDateTime createTime;
}
