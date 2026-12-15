package com.hospital.registration.message.application;

import com.fasterxml.jackson.databind.JsonNode;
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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * 业务事件到站内消息的统一处理器。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MessageEventHandler {

    public static final String SCHEDULE_STOPPED = "SCHEDULE_STOPPED";
    public static final String PAYMENT_SUCCEEDED = "PAYMENT_SUCCEEDED";
    public static final String PAYMENT_FAILED = "PAYMENT_FAILED";
    public static final String PAYMENT_REFUNDED = "PAYMENT_REFUNDED";
    public static final String REGISTRATION_TIMED_OUT = "REGISTRATION_TIMED_OUT";

    private final RegistrationTaskRepository registrationTaskRepository;
    private final MessageApplicationService messageApplicationService;
    private final ObjectMapper objectMapper;

    /**
     * 处理已知事件对象。
     *
     * @param eventType 事件类型
     * @param event 事件对象
     */
    public void handle(String eventType, Object event) {
        switch (eventType) {
            case SCHEDULE_STOPPED ->
                    handleScheduleStopped(((ScheduleStoppedEvent) event).getScheduleId());
            case PAYMENT_SUCCEEDED -> handlePaymentSucceeded((PaymentSucceededEvent) event);
            case PAYMENT_FAILED -> handlePaymentFailed((PaymentFailedEvent) event);
            case PAYMENT_REFUNDED -> handlePaymentRefunded((PaymentRefundedEvent) event);
            case REGISTRATION_TIMED_OUT ->
                    handleRegistrationTimedOut((RegistrationTimedOutEvent) event);
            default -> throw new IllegalArgumentException("未知消息事件类型: " + eventType);
        }
    }

    /**
     * 从持久化的 JSON 载荷重放事件。
     *
     * @param eventType 事件类型
     * @param payload 事件 JSON
     */
    public void handlePayload(String eventType, String payload) {
        JsonNode node;
        try {
            node = objectMapper.readTree(payload);
        } catch (Exception ex) {
            throw new IllegalArgumentException("消息事件载荷解析失败", ex);
        }
        switch (eventType) {
            case SCHEDULE_STOPPED -> handleScheduleStopped(node.path("scheduleId").asLong());
            case PAYMENT_SUCCEEDED -> handlePaymentSucceeded(
                    node.path("userId").asLong(),
                    node.path("registrationId").asLong(),
                    node.path("orderNo").asText(),
                    readAmount(node));
            case PAYMENT_FAILED -> handlePaymentFailed(
                    node.path("userId").asLong(),
                    node.path("registrationId").asLong(),
                    node.path("orderNo").asText());
            case PAYMENT_REFUNDED -> handlePaymentRefunded(
                    node.path("userId").asLong(),
                    node.path("registrationId").asLong(),
                    node.path("orderNo").asText(),
                    readAmount(node));
            case REGISTRATION_TIMED_OUT -> handleRegistrationTimedOut(
                    node.path("userId").asLong(),
                    node.path("registrationId").asLong(),
                    node.path("orderNo").asText());
            default -> throw new IllegalArgumentException("未知消息事件类型: " + eventType);
        }
    }

    /**
     * 将事件序列化为 JSON。
     *
     * @param event 事件对象
     * @return JSON 字符串
     */
    public String serialize(Object event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (Exception ex) {
            throw new IllegalArgumentException("消息事件序列化失败", ex);
        }
    }

    private void handleScheduleStopped(Long scheduleId) {
        List<Registration> registrations = registrationTaskRepository.findStoppedBySchedule(
                scheduleId,
                CancelReason.DOCTOR_STOPPED.getCode(),
                RegStatus.CANCELLED.getCode(),
                RegStatus.CANCELLED_STOP.getCode());
        for (Registration registration : registrations) {
            String content = registration.getStatus() == RegStatus.CANCELLED_STOP.getCode()
                    ? "医生已停诊，您的挂号已取消，请重新选择就诊安排。"
                    : "医生已停诊，您的待支付订单已取消，无需继续支付。";
            messageApplicationService.sendIfAbsent(
                    registration.getUserId(),
                    MessageType.STOP_NOTICE,
                    registration.getId(),
                    "停诊通知",
                    content);
        }
        log.info("停诊通知已处理 scheduleId={}, count={}", scheduleId, registrations.size());
    }

    private void handlePaymentSucceeded(PaymentSucceededEvent event) {
        handlePaymentSucceeded(event.getUserId(), event.getRegistrationId(),
                event.getOrderNo(), event.getAmount());
    }

    private void handlePaymentSucceeded(Long userId, Long registrationId,
                                        String orderNo, BigDecimal amount) {
        messageApplicationService.sendIfAbsent(
                userId,
                MessageType.PAY_NOTICE,
                registrationId,
                "支付成功通知",
                "您的挂号已支付成功，订单号：" + orderNo
                        + "，挂号费：" + amount.toPlainString() + " 元。");
        log.info("支付成功通知已处理 registrationId={}", registrationId);
    }

    private void handlePaymentFailed(PaymentFailedEvent event) {
        handlePaymentFailed(event.getUserId(), event.getRegistrationId(),
                event.getOrderNo());
    }

    private void handlePaymentFailed(Long userId, Long registrationId,
                                     String orderNo) {
        messageApplicationService.sendIfAbsent(
                userId,
                MessageType.PAY_FAIL_NOTICE,
                registrationId,
                "支付失败通知",
                "您的挂号支付失败，订单号：" + orderNo
                        + "，可在待支付订单中重新支付。");
        log.info("支付失败通知已处理 registrationId={}", registrationId);
    }

    private void handlePaymentRefunded(PaymentRefundedEvent event) {
        handlePaymentRefunded(event.getUserId(), event.getRegistrationId(),
                event.getOrderNo(), event.getAmount());
    }

    private void handlePaymentRefunded(Long userId, Long registrationId,
                                       String orderNo, BigDecimal amount) {
        messageApplicationService.sendIfAbsent(
                userId,
                MessageType.REFUND_NOTICE,
                registrationId,
                "退款通知",
                "订单号：" + orderNo + " 已取消，挂号费 "
                        + amount.toPlainString() + " 元已模拟退款。");
        log.info("退款通知已处理 registrationId={}", registrationId);
    }

    private void handleRegistrationTimedOut(RegistrationTimedOutEvent event) {
        handleRegistrationTimedOut(event.getUserId(), event.getRegistrationId(), event.getOrderNo());
    }

    private void handleRegistrationTimedOut(Long userId, Long registrationId, String orderNo) {
        messageApplicationService.sendIfAbsent(
                userId,
                MessageType.PAY_TIMEOUT_NOTICE,
                registrationId,
                "支付超时通知",
                "订单号：" + orderNo + " 超过支付时限，已自动取消，号源已释放。");
        log.info("支付超时通知已处理 registrationId={}", registrationId);
    }

    private BigDecimal readAmount(JsonNode node) {
        return node.path("amount").decimalValue()
                .setScale(2, RoundingMode.HALF_UP);
    }
}
