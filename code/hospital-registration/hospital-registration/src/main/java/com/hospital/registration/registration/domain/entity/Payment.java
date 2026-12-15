package com.hospital.registration.registration.domain.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 支付单实体。
 */
@Data
public class Payment {

    private Long id;

    /** 关联挂号单 */
    private Long registrationId;

    /** 支付幂等键 */
    private String outTradeNo;

    /** 支付金额 */
    private BigDecimal amount;

    /** 状态（0待支付/1成功/2失败/3已关闭/4已退款） */
    private Integer status;

    /** 支付完成时间 */
    private LocalDateTime payTime;

    /** 模拟退款完成时间 */
    private LocalDateTime refundTime;

    private LocalDateTime createTime;
}
