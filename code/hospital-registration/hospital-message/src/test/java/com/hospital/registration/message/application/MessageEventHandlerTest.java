package com.hospital.registration.message.application;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.registration.common.enums.CancelReason;
import com.hospital.registration.common.enums.MessageType;
import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.common.event.PaymentFailedEvent;
import com.hospital.registration.common.event.PaymentRefundedEvent;
import com.hospital.registration.common.event.PaymentSucceededEvent;
import com.hospital.registration.common.event.RegistrationTimedOutEvent;
import com.hospital.registration.common.event.ScheduleStoppedEvent;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.domain.repository.RegistrationTaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 消息事件处理器测试。
 */
@ExtendWith(MockitoExtension.class)
class MessageEventHandlerTest {

    @Mock
    private RegistrationTaskRepository registrationTaskRepository;

    @Mock
    private MessageApplicationService messageApplicationService;

    private MessageEventHandler handler;

    @BeforeEach
    void setUp() {
        handler = new MessageEventHandler(
                registrationTaskRepository, messageApplicationService, new ObjectMapper());
    }

    @Test
    @DisplayName("停诊后通知被取消用户")
    void handleScheduleStopped_sendsNotices() {
        Registration registration = new Registration();
        registration.setId(20L);
        registration.setUserId(4L);
        registration.setStatus(RegStatus.CANCELLED_STOP.getCode());
        when(registrationTaskRepository.findStoppedBySchedule(
                8L, CancelReason.DOCTOR_STOPPED.getCode(),
                RegStatus.CANCELLED.getCode(), RegStatus.CANCELLED_STOP.getCode()))
                .thenReturn(List.of(registration));

        handler.handle(MessageEventHandler.SCHEDULE_STOPPED, new ScheduleStoppedEvent(8L));

        verify(messageApplicationService).sendIfAbsent(
                4L, MessageType.STOP_NOTICE, 20L, "停诊通知",
                "医生已停诊，您的挂号已取消，请重新选择就诊安排。");
    }

    @Test
    @DisplayName("支付成功事件写入支付成功消息")
    void handlePaymentSucceeded_sendsNotice() {
        handler.handle(MessageEventHandler.PAYMENT_SUCCEEDED,
                new PaymentSucceededEvent(4L, 20L, "ORDER-20", new BigDecimal("20.00")));

        verify(messageApplicationService).sendIfAbsent(
                4L, MessageType.PAY_NOTICE, 20L, "支付成功通知",
                "您的挂号已支付成功，订单号：ORDER-20，挂号费：20.00 元。");
    }

    @Test
    @DisplayName("支付失败事件写入失败消息")
    void handlePaymentFailed_sendsNotice() {
        handler.handle(MessageEventHandler.PAYMENT_FAILED,
                new PaymentFailedEvent(4L, 20L, "ORDER-20", new BigDecimal("20.00")));

        verify(messageApplicationService).sendIfAbsent(
                4L, MessageType.PAY_FAIL_NOTICE, 20L, "支付失败通知",
                "您的挂号支付失败，订单号：ORDER-20，可在待支付订单中重新支付。");
    }

    @Test
    @DisplayName("支付超时事件写入超时消息")
    void handleRegistrationTimedOut_sendsNotice() {
        handler.handle(MessageEventHandler.REGISTRATION_TIMED_OUT,
                new RegistrationTimedOutEvent(4L, 20L, "ORDER-20"));

        verify(messageApplicationService).sendIfAbsent(
                4L, MessageType.PAY_TIMEOUT_NOTICE, 20L, "支付超时通知",
                "订单号：ORDER-20 超过支付时限，已自动取消，号源已释放。");
    }

    @Test
    @DisplayName("退款事件写入退款消息")
    void handlePaymentRefunded_sendsNotice() {
        handler.handle(MessageEventHandler.PAYMENT_REFUNDED,
                new PaymentRefundedEvent(4L, 20L, "ORDER-20", new BigDecimal("20.00")));

        verify(messageApplicationService).sendIfAbsent(
                4L, MessageType.REFUND_NOTICE, 20L, "退款通知",
                "订单号：ORDER-20 已取消，挂号费 20.00 元已模拟退款。");
    }

    @Test
    @DisplayName("持久化载荷可重放支付成功事件")
    void handlePayload_replaysPaymentEvent() {
        handler.handlePayload(MessageEventHandler.PAYMENT_SUCCEEDED,
                "{\"userId\":4,\"registrationId\":20,\"orderNo\":\"ORDER-20\",\"amount\":20.00}");

        verify(messageApplicationService).sendIfAbsent(
                4L, MessageType.PAY_NOTICE, 20L, "支付成功通知",
                "您的挂号已支付成功，订单号：ORDER-20，挂号费：20.00 元。");
    }
}
