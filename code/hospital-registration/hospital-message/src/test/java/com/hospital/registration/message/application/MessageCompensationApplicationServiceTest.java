package com.hospital.registration.message.application;

import com.hospital.registration.message.domain.entity.MessageDeliveryFailure;
import com.hospital.registration.message.domain.repository.MessageDeliveryFailureRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 消息事件补偿服务测试。
 */
@ExtendWith(MockitoExtension.class)
class MessageCompensationApplicationServiceTest {

    @Mock
    private MessageDeliveryFailureRepository failureRepository;

    @Mock
    private MessageEventHandler eventHandler;

    @InjectMocks
    private MessageCompensationApplicationService service;

    @Test
    @DisplayName("失败事件序列化后写入补偿表")
    void recordFailure_savesSerializedEvent() {
        when(eventHandler.serialize(any())).thenReturn("{\"scheduleId\":8}");

        service.recordFailure(
                MessageEventHandler.SCHEDULE_STOPPED,
                "event",
                new IllegalStateException("temporary failure"));

        ArgumentCaptor<LocalDateTime> nextRetryCaptor =
                ArgumentCaptor.forClass(LocalDateTime.class);
        verify(failureRepository).save(
                eq(MessageEventHandler.SCHEDULE_STOPPED),
                eq("{\"scheduleId\":8}"),
                nextRetryCaptor.capture(),
                eq("temporary failure"));
        assertEquals(true, nextRetryCaptor.getValue().isAfter(LocalDateTime.now()));
    }

    @Test
    @DisplayName("到期补偿成功后标记完成")
    void retryDue_successMarksCompleted() {
        MessageDeliveryFailure failure = failure(1L, 0);
        when(failureRepository.findDue(any(), eq(50))).thenReturn(List.of(failure));

        int succeeded = service.retryDue();

        assertEquals(1, succeeded);
        verify(eventHandler).handlePayload(failure.getEventType(), failure.getPayload());
        verify(failureRepository).markSuccess(1L);
    }

    @Test
    @DisplayName("补偿失败未达上限时安排下次重试")
    void retryDue_failureSchedulesRetry() {
        MessageDeliveryFailure failure = failure(1L, 0);
        when(failureRepository.findDue(any(), eq(50))).thenReturn(List.of(failure));
        doThrow(new IllegalStateException("db down"))
                .when(eventHandler).handlePayload(failure.getEventType(), failure.getPayload());

        int succeeded = service.retryDue();

        assertEquals(0, succeeded);
        verify(failureRepository).markRetry(
                eq(1L), eq(1), any(LocalDateTime.class), eq("db down"));
    }

    @Test
    @DisplayName("补偿达到三次失败后终止")
    void retryDue_thirdFailureMarksDead() {
        MessageDeliveryFailure failure = failure(1L, 2);
        when(failureRepository.findDue(any(), eq(50))).thenReturn(List.of(failure));
        doThrow(new IllegalStateException("db down"))
                .when(eventHandler).handlePayload(failure.getEventType(), failure.getPayload());

        service.retryDue();

        verify(failureRepository).markDead(1L, "db down");
    }

    private MessageDeliveryFailure failure(Long id, int retryCount) {
        MessageDeliveryFailure failure = new MessageDeliveryFailure();
        failure.setId(id);
        failure.setEventType(MessageEventHandler.PAYMENT_SUCCEEDED);
        failure.setPayload("{}");
        failure.setRetryCount(retryCount);
        return failure;
    }
}
