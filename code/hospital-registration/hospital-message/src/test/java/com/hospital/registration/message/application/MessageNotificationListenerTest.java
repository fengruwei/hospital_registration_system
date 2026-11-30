package com.hospital.registration.message.application;

import com.hospital.registration.common.enums.CancelReason;
import com.hospital.registration.common.enums.MessageType;
import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.common.event.PaymentSucceededEvent;
import com.hospital.registration.common.event.PaymentFailedEvent;
import com.hospital.registration.common.event.ScheduleStoppedEvent;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.domain.repository.RegistrationTaskRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 业务消息监听器测试。
 */
@ExtendWith(MockitoExtension.class)
class MessageNotificationListenerTest {

    @Mock
    private RegistrationTaskRepository registrationTaskRepository;

    @Mock
    private MessageApplicationService messageApplicationService;

    @InjectMocks
    private MessageNotificationListener listener;

    @Test
    @DisplayName("停诊后通知待支付和待就诊被取消的用户")
    void onScheduleStopped_sendsNotices() {
        Registration registration = new Registration();
        registration.setId(20L);
        registration.setUserId(4L);
        registration.setStatus(RegStatus.CANCELLED_STOP.getCode());
        when(registrationTaskRepository.findStoppedBySchedule(
                8L, CancelReason.DOCTOR_STOPPED.getCode(),
                RegStatus.CANCELLED.getCode(), RegStatus.CANCELLED_STOP.getCode()))
                .thenReturn(List.of(registration));

        listener.onScheduleStopped(new ScheduleStoppedEvent(8L));

        verify(messageApplicationService).sendIfAbsent(
                4L, MessageType.STOP_NOTICE, 20L, "停诊通知",
                "医生已停诊，您的挂号已取消，请重新选择就诊安排。");
    }

    @Test
    @DisplayName("支付成功后发送支付通知")
    void onPaymentSucceeded_sendsNotice() {
        listener.onPaymentSucceeded(new PaymentSucceededEvent(
                4L, 20L, "ORDER-20", new BigDecimal("20.00")));

        verify(messageApplicationService).sendIfAbsent(
                4L, MessageType.PAY_NOTICE, 20L, "支付成功通知",
                "您的挂号已支付成功，订单号：ORDER-20，挂号费：20.00 元。");
    }

    @Test
    @DisplayName("支付失败后发送失败通知")
    void onPaymentFailed_sendsNotice() {
        listener.onPaymentFailed(new PaymentFailedEvent(
                4L, 20L, "ORDER-20", new BigDecimal("20.00")));

        verify(messageApplicationService).sendIfAbsent(
                4L, MessageType.PAY_FAIL_NOTICE, 20L, "支付失败通知",
                "您的挂号支付失败，订单号：ORDER-20，可在待支付订单中重新支付。");
    }
}
