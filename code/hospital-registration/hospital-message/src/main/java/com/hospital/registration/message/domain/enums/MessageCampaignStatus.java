package com.hospital.registration.message.domain.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 管理员公告状态。
 */
@Getter
public enum MessageCampaignStatus {

    DRAFT(0, "草稿"),
    PUBLISHED(1, "已发布"),
    WITHDRAWN(2, "已撤回");

    private final int code;

    private final String desc;

    MessageCampaignStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static MessageCampaignStatus of(int code) {
        return Arrays.stream(values())
                .filter(status -> status.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("非法公告状态: " + code));
    }
}
