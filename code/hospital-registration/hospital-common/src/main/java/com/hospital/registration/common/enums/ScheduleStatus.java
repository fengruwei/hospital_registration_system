package com.hospital.registration.common.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 排班状态枚举。
 */
@Getter
public enum ScheduleStatus {

    NORMAL(0, "正常"),
    STOPPED(1, "停诊"),
    FINISHED(2, "已结束");

    private final int code;
    private final String desc;

    ScheduleStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static ScheduleStatus of(int code) {
        return Arrays.stream(values())
                .filter(s -> s.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("非法排班状态: " + code));
    }
}
