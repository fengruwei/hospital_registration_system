package com.hospital.registration.message.domain.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 管理员公告目标类型。
 */
@Getter
public enum MessageTargetType {

    ALL_PATIENTS(0, "全部患者"),
    SPECIFIED_PATIENT(1, "指定患者");

    private final int code;

    private final String desc;

    MessageTargetType(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static MessageTargetType of(int code) {
        return Arrays.stream(values())
                .filter(type -> type.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("非法公告目标类型: " + code));
    }
}
