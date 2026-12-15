package com.hospital.registration.common.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 号源状态枚举。
 */
@Getter
public enum SourceStatus {

    AVAILABLE(0, "可用"),
    LOCKED(1, "锁定"),
    OCCUPIED(2, "占用"),
    INVALID(3, "失效");

    private final int code;
    private final String desc;

    SourceStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static SourceStatus of(int code) {
        return Arrays.stream(values())
                .filter(s -> s.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("非法号源状态: " + code));
    }
}
