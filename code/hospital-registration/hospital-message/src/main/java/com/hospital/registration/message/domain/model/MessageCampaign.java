package com.hospital.registration.message.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理员公告领域对象。
 */
@Data
public class MessageCampaign {

    private Long id;

    private String title;

    private String content;

    private Integer targetType;

    private Long targetUserId;

    private String targetName;

    private Integer status;

    private Long senderId;

    private LocalDateTime publishTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
