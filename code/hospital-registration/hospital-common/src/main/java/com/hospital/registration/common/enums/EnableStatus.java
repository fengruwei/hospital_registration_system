package com.hospital.registration.common.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 通用启用状态。
 */
@Getter
public enum EnableStatus {

    DISABLED(0, "停用"),
    ENABLED(1, "启用");

    private final int code;

    private final String desc;

    EnableStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static EnableStatus of(int code) {
        return Arrays.stream(values())
                .filter(status -> status.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("非法启用状态: " + code));
    }
}
