package com.hospital.registration.message.application;

import com.hospital.registration.common.event.PaymentSucceededEvent;
import com.hospital.registration.common.event.ScheduleStoppedEvent;
import com.hospital.registration.common.enums.CancelReason;
import com.hospital.registration.common.enums.MessageType;
import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.infrastructure.mapper.RegistrationMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;

/**
 * 业务事件到站内消息的监听器。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageNotificationListener {

    private final RegistrationMapper registrationMapper;
    private final MessageApplicationService messageApplicationService;

    /**
     * 停诊后通知所有被停诊取消的挂号用户。
     *
     * @param event 停诊事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onScheduleStopped(ScheduleStoppedEvent event) {
        List<Registration> registrations = registrationMapper.selectStoppedBySchedule(
                event.getScheduleId(),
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
        log.info("停诊通知已处理 scheduleId={}, count={}", event.getScheduleId(), registrations.size());
    }

    /**
     * 支付成功后发送支付结果通知。
     *
     * @param event 支付成功事件
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentSucceeded(PaymentSucceededEvent event) {
        messageApplicationService.sendIfAbsent(
                event.getUserId(),
                MessageType.PAY_NOTICE,
                event.getRegistrationId(),
                "支付成功通知",
                "您的挂号已支付成功，订单号：" + event.getOrderNo()
                        + "，挂号费：" + event.getAmount().toPlainString() + " 元。");
        log.info("支付成功通知已处理 registrationId={}", event.getRegistrationId());
    }
}
