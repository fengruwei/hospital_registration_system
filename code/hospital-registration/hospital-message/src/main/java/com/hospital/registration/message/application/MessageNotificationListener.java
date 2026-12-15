package com.hospital.registration.message.application;

import com.hospital.registration.common.event.PaymentFailedEvent;
import com.hospital.registration.common.event.PaymentRefundedEvent;
import com.hospital.registration.common.event.PaymentSucceededEvent;
import com.hospital.registration.common.event.RegistrationTimedOutEvent;
import com.hospital.registration.common.event.ScheduleStoppedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 业务事件到站内消息的异步监听器。
 * <p>单次事件最多立即重试一次，仍失败则写入补偿表。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageNotificationListener {

    private final MessageEventHandler eventHandler;
    private final MessageCompensationApplicationService compensationService;

    /**
     * 停诊后通知所有被停诊取消的挂号用户。
     *
     * @param event 停诊事件
     */
    @Async("messageEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onScheduleStopped(ScheduleStoppedEvent event) {
        dispatch(MessageEventHandler.SCHEDULE_STOPPED, event);
    }

    /**
     * 支付成功后发送支付结果通知。
     *
     * @param event 支付成功事件
     */
    @Async("messageEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentSucceeded(PaymentSucceededEvent event) {
        dispatch(MessageEventHandler.PAYMENT_SUCCEEDED, event);
    }

    /**
     * 支付失败后发送失败通知。
     *
     * @param event 支付失败事件
     */
    @Async("messageEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentFailed(PaymentFailedEvent event) {
        dispatch(MessageEventHandler.PAYMENT_FAILED, event);
    }

    /**
     * 支付超时关闭后发送超时通知。
     *
     * @param event 超时关闭事件
     */
    @Async("messageEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRegistrationTimedOut(RegistrationTimedOutEvent event) {
        dispatch(MessageEventHandler.REGISTRATION_TIMED_OUT, event);
    }

    /**
     * 模拟退款完成后发送退款通知。
     *
     * @param event 退款事件
     */
    @Async("messageEventExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPaymentRefunded(PaymentRefundedEvent event) {
        dispatch(MessageEventHandler.PAYMENT_REFUNDED, event);
    }

    private void dispatch(String eventType, Object event) {
        try {
            eventHandler.handle(eventType, event);
        } catch (RuntimeException firstFailure) {
            log.warn("消息事件处理失败，立即重试 type={}: {}",
                    eventType, firstFailure.getMessage());
            try {
                eventHandler.handle(eventType, event);
            } catch (RuntimeException secondFailure) {
                log.error("消息事件重试仍失败，转入补偿 type={}: {}",
                        eventType, secondFailure.getMessage());
                compensationService.recordFailure(eventType, event, secondFailure);
            }
        }
    }
}
