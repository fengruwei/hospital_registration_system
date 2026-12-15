package com.hospital.registration.message.infrastructure.repository;

import com.hospital.registration.message.domain.entity.MessageDeliveryFailure;
import com.hospital.registration.message.domain.repository.MessageDeliveryFailureRepository;
import com.hospital.registration.message.infrastructure.mapper.MessageDeliveryFailureMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息投递失败补偿仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class MessageDeliveryFailureRepositoryImpl implements MessageDeliveryFailureRepository {

    private final MessageDeliveryFailureMapper failureMapper;

    @Override
    public void save(String eventType, String payload,
                     LocalDateTime nextRetryAt, String lastError) {
        failureMapper.insertFailure(eventType, payload, nextRetryAt, lastError);
    }

    @Override
    public List<MessageDeliveryFailure> findDue(LocalDateTime now, int limit) {
        return failureMapper.selectDue(now, limit);
    }

    @Override
    public void markSuccess(Long id) {
        failureMapper.updateSuccess(id);
    }

    @Override
    public void markRetry(Long id, int retryCount,
                          LocalDateTime nextRetryAt, String lastError) {
        failureMapper.updateRetry(id, retryCount, nextRetryAt, lastError);
    }

    @Override
    public void markDead(Long id, String lastError) {
        failureMapper.updateDead(id, lastError);
    }
}
