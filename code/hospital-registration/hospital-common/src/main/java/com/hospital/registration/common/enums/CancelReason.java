package com.hospital.registration.common.enums;

import lombok.Getter;

/**
 * 挂号单取消原因。
 */
@Getter
public enum CancelReason {

    USER_CANCELLED("USER_CANCELLED", "用户取消"),
    PAYMENT_TIMEOUT("PAYMENT_TIMEOUT", "超时未支付"),
    DOCTOR_STOPPED("DOCTOR_STOPPED", "医生停诊");

    private final String code;
    private final String desc;

    CancelReason(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }
}
