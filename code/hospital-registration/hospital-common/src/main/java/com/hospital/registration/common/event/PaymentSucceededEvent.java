package com.hospital.registration.common.event;

import java.math.BigDecimal;

/**
 * 挂号支付成功事件。
 */
public class PaymentSucceededEvent {

    private final Long userId;
    private final Long registrationId;
    private final String orderNo;
    private final BigDecimal amount;

    public PaymentSucceededEvent(Long userId, Long registrationId,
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
