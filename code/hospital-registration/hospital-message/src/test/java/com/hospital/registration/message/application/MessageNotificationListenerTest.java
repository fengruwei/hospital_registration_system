package com.hospital.registration.message.application;

import com.hospital.registration.common.event.PaymentFailedEvent;
import com.hospital.registration.common.event.PaymentRefundedEvent;
import com.hospital.registration.common.event.PaymentSucceededEvent;
import com.hospital.registration.common.event.RegistrationTimedOutEvent;
import com.hospital.registration.common.event.ScheduleStoppedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * 业务消息异步监听器测试。
 */
@ExtendWith(MockitoExtension.class)
class MessageNotificationListenerTest {

    @Mock
    private MessageEventHandler eventHandler;

    @Mock
    private MessageCompensationApplicationService compensationService;

    @InjectMocks
    private MessageNotificationListener listener;

    @Test
    @DisplayName("停诊事件交给统一消息处理器")
    void onScheduleStopped_dispatchesEvent() {
        ScheduleStoppedEvent event = new ScheduleStoppedEvent(8L);

        listener.onScheduleStopped(event);

        verify(eventHandler).handle(MessageEventHandler.SCHEDULE_STOPPED, event);
    }

    @Test
    @DisplayName("支付成功事件交给统一消息处理器")
    void onPaymentSucceeded_dispatchesEvent() {
        PaymentSucceededEvent event =
                new PaymentSucceededEvent(4L, 20L, "ORDER-20", new BigDecimal("20.00"));

        listener.onPaymentSucceeded(event);

        verify(eventHandler).handle(MessageEventHandler.PAYMENT_SUCCEEDED, event);
    }

    @Test
    @DisplayName("支付失败事件交给统一消息处理器")
    void onPaymentFailed_dispatchesEvent() {
        PaymentFailedEvent event =
                new PaymentFailedEvent(4L, 20L, "ORDER-20", new BigDecimal("20.00"));

        listener.onPaymentFailed(event);

        verify(eventHandler).handle(MessageEventHandler.PAYMENT_FAILED, event);
    }

    @Test
    @DisplayName("支付超时事件交给统一消息处理器")
    void onRegistrationTimedOut_dispatchesEvent() {
        RegistrationTimedOutEvent event = new RegistrationTimedOutEvent(4L, 20L, "ORDER-20");

        listener.onRegistrationTimedOut(event);

        verify(eventHandler).handle(MessageEventHandler.REGISTRATION_TIMED_OUT, event);
    }

    @Test
    @DisplayName("退款事件交给统一消息处理器")
    void onPaymentRefunded_dispatchesEvent() {
        PaymentRefundedEvent event =
                new PaymentRefundedEvent(4L, 20L, "ORDER-20", new BigDecimal("20.00"));

        listener.onPaymentRefunded(event);

        verify(eventHandler).handle(MessageEventHandler.PAYMENT_REFUNDED, event);
    }

    @Test
    @DisplayName("连续两次失败后写入消息补偿")
    void dispatch_secondFailure_recordsCompensation() {
        RegistrationTimedOutEvent event = new RegistrationTimedOutEvent(4L, 20L, "ORDER-20");
        doThrow(new IllegalStateException("db down"))
                .when(eventHandler).handle(MessageEventHandler.REGISTRATION_TIMED_OUT, event);

        listener.onRegistrationTimedOut(event);

        verify(eventHandler, times(2))
                .handle(MessageEventHandler.REGISTRATION_TIMED_OUT, event);
        verify(compensationService).recordFailure(
                eq(MessageEventHandler.REGISTRATION_TIMED_OUT), eq(event), any(RuntimeException.class));
    }

    @Test
    @DisplayName("首次失败后立即重试成功，不写入补偿")
    void dispatch_firstFailure_retrySucceedsWithoutCompensation() {
        RegistrationTimedOutEvent event = new RegistrationTimedOutEvent(4L, 20L, "ORDER-20");
        doThrow(new IllegalStateException("temporary"))
                .doNothing()
                .when(eventHandler).handle(MessageEventHandler.REGISTRATION_TIMED_OUT, event);

        listener.onRegistrationTimedOut(event);

        verify(eventHandler, times(2))
                .handle(MessageEventHandler.REGISTRATION_TIMED_OUT, event);
        verify(compensationService, times(0))
                .recordFailure(any(), any(), any());
    }
}
