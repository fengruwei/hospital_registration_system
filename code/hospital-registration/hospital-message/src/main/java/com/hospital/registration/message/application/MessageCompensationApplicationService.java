package com.hospital.registration.message.application;

import com.hospital.registration.message.domain.entity.MessageDeliveryFailure;
import com.hospital.registration.message.domain.repository.MessageDeliveryFailureRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息通知失败记录与定时补偿。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MessageCompensationApplicationService {

    private static final int MAX_RETRY_COUNT = 3;
    private static final int BATCH_SIZE = 50;
    private static final int ERROR_MAX_LENGTH = 1000;

    private final MessageDeliveryFailureRepository failureRepository;
    private final MessageEventHandler eventHandler;

    /**
     * 在独立事务中记录投递失败，避免被原业务事务回滚。
     *
     * @param eventType 事件类型
     * @param event 事件对象
     * @param exception 失败异常
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(String eventType, Object event, RuntimeException exception) {
        try {
            String payload = eventHandler.serialize(event);
            failureRepository.save(
                    eventType,
                    payload,
                    LocalDateTime.now().plusMinutes(1),
                    truncate(exception.getMessage()));
        } catch (RuntimeException ex) {
            log.error("记录消息补偿任务失败 eventType={}: {}", eventType, ex.getMessage());
        }
    }

    /**
     * 重试到期的失败事件。
     *
     * @return 本次补偿成功数量
     */
    public int retryDue() {
        LocalDateTime now = LocalDateTime.now();
        List<MessageDeliveryFailure> failures =
                failureRepository.findDue(now, BATCH_SIZE);
        int succeeded = 0;
        for (MessageDeliveryFailure failure : failures) {
            try {
                eventHandler.handlePayload(failure.getEventType(), failure.getPayload());
                failureRepository.markSuccess(failure.getId());
                succeeded++;
            } catch (RuntimeException ex) {
                retryOrDead(failure, ex);
            }
        }
        return succeeded;
    }

    private void retryOrDead(MessageDeliveryFailure failure, RuntimeException exception) {
        int retryCount = failure.getRetryCount() == null ? 0 : failure.getRetryCount();
        int nextRetryCount = retryCount + 1;
        String error = truncate(exception.getMessage());
        if (nextRetryCount >= MAX_RETRY_COUNT) {
            failureRepository.markDead(failure.getId(), error);
            log.error("消息补偿达到最大重试次数 id={} type={}: {}",
                    failure.getId(), failure.getEventType(), error);
            return;
        }
        failureRepository.markRetry(
                failure.getId(),
                nextRetryCount,
                LocalDateTime.now().plusMinutes(5L * nextRetryCount),
                error);
        log.warn("消息补偿第 {} 次失败，稍后重试 id={} type={}: {}",
                nextRetryCount, failure.getId(), failure.getEventType(), error);
    }

    private String truncate(String message) {
        String value = message == null || message.isBlank() ? "未知错误" : message;
        return value.length() <= ERROR_MAX_LENGTH
                ? value
                : value.substring(0, ERROR_MAX_LENGTH);
    }
}
