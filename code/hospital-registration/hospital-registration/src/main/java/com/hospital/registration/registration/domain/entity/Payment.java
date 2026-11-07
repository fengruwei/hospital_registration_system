package com.hospital.registration.registration.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付单实体。
 */
@Data
@TableName("t_payment")
public class Payment {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联挂号单 */
    private Long registrationId;

    /** 支付幂等键 */
    private String outTradeNo;

    /** 支付金额 */
    private BigDecimal amount;

    /** 状态（0待支付/1成功/2失败） */
    private Integer status;

    /** 支付完成时间 */
    private LocalDateTime payTime;

    private LocalDateTime createTime;
}
