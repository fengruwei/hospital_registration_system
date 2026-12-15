package com.hospital.registration.common.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 支付状态枚举。
 */
@Getter
public enum PaymentStatus {

    PENDING(0, "待支付"),
    SUCCESS(1, "成功"),
    FAILED(2, "失败"),
    CLOSED(3, "已关闭"),
    REFUNDED(4, "已退款");

    private final int code;
    private final String desc;

    PaymentStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static PaymentStatus of(int code) {
        return Arrays.stream(values())
                .filter(s -> s.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("非法支付状态: " + code));
    }
}
