package com.hospital.registration.common.event;

import java.math.BigDecimal;

/**
 * 挂号取消后的模拟退款完成事件。
 */
public class PaymentRefundedEvent {

    private final Long userId;
    private final Long registrationId;
    private final String orderNo;
    private final BigDecimal amount;

    public PaymentRefundedEvent(Long userId, Long registrationId,
                                String orderNo, BigDecimal amount) {
        this.userId = userId;
        this.registrationId = registrationId;
        this.orderNo = orderNo;
        this.amount = amount;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getRegistrationId() {
        return registrationId;
    }

    public String getOrderNo() {
        return orderNo;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
