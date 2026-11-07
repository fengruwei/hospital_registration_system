package com.hospital.registration.common.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 用户类型枚举。
 */
@Getter
public enum UserType {

    PATIENT(0, "患者"),
    DOCTOR(1, "医生"),
    ADMIN(2, "管理员");

    private final int code;
    private final String desc;

    UserType(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static UserType of(int code) {
        return Arrays.stream(values())
                .filter(t -> t.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("非法用户类型: " + code));
    }
}
