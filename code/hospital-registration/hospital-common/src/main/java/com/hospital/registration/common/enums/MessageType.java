package com.hospital.registration.common.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 站内消息业务类型枚举。
 */
@Getter
public enum MessageType {

    VISIT_REMIND(0, "就诊提醒"),
    STOP_NOTICE(1, "停诊通知"),
    PAY_NOTICE(2, "支付通知"),
    SYSTEM_NOTICE(3, "系统通知"),
    PAY_FAIL_NOTICE(4, "支付失败通知"),
    PAY_TIMEOUT_NOTICE(5, "支付超时通知"),
    REFUND_NOTICE(6, "退款通知");

    private final int code;
    private final String desc;

    MessageType(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static MessageType of(int code) {
        return Arrays.stream(values())
                .filter(t -> t.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("非法消息类型: " + code));
    }
}
