package com.hospital.registration.message.domain.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 异步消息投递失败补偿记录。
 */
@Data
public class MessageDeliveryFailure {

    private Long id;

    private String eventType;

    private String payload;

    private Integer retryCount;

    private Integer status;

    private LocalDateTime nextRetryAt;

    private String lastError;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
