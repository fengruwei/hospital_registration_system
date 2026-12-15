package com.hospital.registration.common.event;

/**
 * 待支付挂号单超时关闭事件。
 */
public class RegistrationTimedOutEvent {

    private final Long userId;
    private final Long registrationId;
    private final String orderNo;

    public RegistrationTimedOutEvent(Long userId, Long registrationId, String orderNo) {
        this.userId = userId;
        this.registrationId = registrationId;
        this.orderNo = orderNo;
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
}
