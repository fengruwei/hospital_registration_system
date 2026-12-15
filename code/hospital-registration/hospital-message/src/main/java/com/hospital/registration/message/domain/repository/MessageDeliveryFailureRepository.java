package com.hospital.registration.message.domain.repository;

import com.hospital.registration.message.domain.entity.MessageDeliveryFailure;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息投递失败补偿仓储。
 */
public interface MessageDeliveryFailureRepository {

    void save(String eventType, String payload, LocalDateTime nextRetryAt, String lastError);

    List<MessageDeliveryFailure> findDue(LocalDateTime now, int limit);

    void markSuccess(Long id);

    void markRetry(Long id, int retryCount, LocalDateTime nextRetryAt, String lastError);

    void markDead(Long id, String lastError);
}
