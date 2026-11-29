package com.hospital.registration.registration.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 挂号单实体（7 状态状态机 + 乐观锁）。
 */
@Data
@TableName("t_registration")
public class Registration {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 挂号患者 */
    private Long userId;

    /** 所属排班 */
    private Long scheduleId;

    /** 占用号源 */
    private Long sourceId;

    /** 接诊医生（冗余） */
    private Long doctorId;

    /** 业务订单号 */
    private String orderNo;

    /** 状态（0待支付/1待就诊/2已报到/3已完成/4已取消/5停诊取消/6爽约） */
    private Integer status;

    /** 取消原因（USER_CANCELLED/PAYMENT_TIMEOUT/DOCTOR_STOPPED） */
    private String cancelReason;

    /** 挂号费金额 */
    private BigDecimal amount;

    /** 乐观锁版本号 */
    @Version
    private Integer version;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
