package com.hospital.registration.registration.application;

import com.hospital.registration.auth.domain.model.CurrentUser;
import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.common.enums.PaymentStatus;
import com.hospital.registration.common.enums.PaymentCallbackResult;
import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.common.enums.CancelReason;
import com.hospital.registration.common.enums.ScheduleStatus;
import com.hospital.registration.common.event.PaymentSucceededEvent;
import com.hospital.registration.common.event.PaymentFailedEvent;
import com.hospital.registration.common.event.PaymentRefundedEvent;
import com.hospital.registration.common.event.RegistrationTimedOutEvent;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.registration.application.dto.CreateRegistrationCommand;
import com.hospital.registration.registration.domain.entity.Payment;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.domain.repository.RegistrationApplicationRepository;
import com.hospital.registration.registration.domain.repository.RegistrationUsageRepository;
import com.hospital.registration.registration.domain.service.RegistrationStateMachine;
import com.hospital.registration.registration.domain.service.SourceLockService;
import com.hospital.registration.schedule.domain.entity.Schedule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 挂号应用服务测试（支付幂等）。
 */
@ExtendWith(MockitoExtension.class)
class RegistrationApplicationServiceTest {

    @Mock
    private RegistrationApplicationRepository registrationRepository;

    @Mock
    private SourceLockService sourceLockService;

    @Mock
    private RegistrationStateMachine stateMachine;

    @Mock
    private RegistrationUsageRepository registrationUsageRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private RegistrationApplicationService service;

    private Payment payment;
    private Registration reg;

    @BeforeEach
    void setUp() {
        payment = new Payment();
        payment.setId(1L);
        payment.setRegistrationId(10L);
        payment.setOutTradeNo("TEST_OUT_TRADE_NO");
        payment.setStatus(PaymentStatus.PENDING.getCode());

        reg = new Registration();
        reg.setId(10L);
        reg.setUserId(4L);
        reg.setDoctorId(1L);
        reg.setScheduleId(1L);
        reg.setSourceId(100L);
        reg.setStatus(RegStatus.PENDING_PAY.getCode());
        reg.setOrderNo("ORDER-10");
        reg.setAmount(new BigDecimal("20.00"));

        lenient().when(currentUserProvider.currentUser())
                .thenReturn(new CurrentUser(4L, List.of("PATIENT"), null));
    }

    @Test
    @DisplayName("支付成功：待支付 → 待就诊")
    void pay_success() {
        when(registrationRepository.findPaymentByOutTradeNo("TEST_OUT_TRADE_NO")).thenReturn(payment);
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);
        Schedule schedule = new Schedule();
        schedule.setId(1L);
        schedule.setStatus(ScheduleStatus.NORMAL.getCode());
        when(registrationRepository.findSchedule(1L)).thenReturn(schedule);

        service.pay("TEST_OUT_TRADE_NO");

        assertEquals(PaymentStatus.SUCCESS.getCode(), payment.getStatus());
        verify(stateMachine).onPaid(reg);
        verify(registrationRepository).updateRegistrationWithVersion(reg);
        verify(sourceLockService).occupy(1L, 100L);
        verify(eventPublisher).publishEvent(any(PaymentSucceededEvent.class));
    }

    @Test
    @DisplayName("排班停诊后拒绝支付")
    void pay_rejectsStoppedSchedule() {
        when(registrationRepository.findPaymentByOutTradeNo("TEST_OUT_TRADE_NO")).thenReturn(payment);
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);
        Schedule schedule = new Schedule();
        schedule.setId(1L);
        schedule.setStatus(ScheduleStatus.STOPPED.getCode());
        when(registrationRepository.findSchedule(1L)).thenReturn(schedule);

        assertThrows(BizException.class, () -> service.pay("TEST_OUT_TRADE_NO"));
        verify(registrationRepository, never()).updatePayment(any());
        verify(stateMachine, never()).onPaid(any());
    }

    @Test
    @DisplayName("支付幂等：重复回调直接返回，不重复流转")
    void pay_idempotent() {
        // 支付单已成功
        payment.setStatus(PaymentStatus.SUCCESS.getCode());
        when(registrationRepository.findPaymentByOutTradeNo("TEST_OUT_TRADE_NO")).thenReturn(payment);
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);

        service.pay("TEST_OUT_TRADE_NO");

        // 不应再次流转状态机
        verify(stateMachine, never()).onPaid(any());
        verify(registrationRepository, never()).updateRegistrationWithVersion(any());
        verify(sourceLockService, never()).occupy(any(), any());
    }

    @Test
    @DisplayName("支付单已关闭后拒绝再次支付")
    void pay_rejectsClosedPayment() {
        payment.setStatus(PaymentStatus.CLOSED.getCode());
        when(registrationRepository.findPaymentByOutTradeNo("TEST_OUT_TRADE_NO")).thenReturn(payment);
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);

        assertThrows(BizException.class, () -> service.pay("TEST_OUT_TRADE_NO"));
        verify(stateMachine, never()).onPaid(any());
    }

    @Test
    @DisplayName("支付成功回调不依赖患者登录态并发布成功事件")
    void paymentCallback_success() {
        when(registrationRepository.findPaymentByOutTradeNo("TEST_OUT_TRADE_NO")).thenReturn(payment);
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);
        Schedule schedule = new Schedule();
        schedule.setId(1L);
        schedule.setStatus(ScheduleStatus.NORMAL.getCode());
        when(registrationRepository.findSchedule(1L)).thenReturn(schedule);

        service.paymentCallback("TEST_OUT_TRADE_NO", PaymentCallbackResult.SUCCESS);

        assertEquals(PaymentStatus.SUCCESS.getCode(), payment.getStatus());
        verify(eventPublisher).publishEvent(any(PaymentSucceededEvent.class));
    }

    @Test
    @DisplayName("支付失败回调更新支付单并发布失败事件")
    void paymentCallback_failed() {
        when(registrationRepository.findPaymentByOutTradeNo("TEST_OUT_TRADE_NO")).thenReturn(payment);
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);

        service.paymentCallback("TEST_OUT_TRADE_NO", PaymentCallbackResult.FAILED);

        assertEquals(PaymentStatus.FAILED.getCode(), payment.getStatus());
        verify(eventPublisher).publishEvent(any(PaymentFailedEvent.class));
        verify(stateMachine, never()).onPaid(any());
        verify(registrationRepository, never()).updateRegistrationWithVersion(any());
    }

    @Test
    @DisplayName("支付拒绝非本人订单")
    void pay_rejectsOtherUsersOrder() {
        reg.setUserId(5L);
        when(registrationRepository.findPaymentByOutTradeNo("TEST_OUT_TRADE_NO")).thenReturn(payment);
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);

        assertThrows(BizException.class, () -> service.pay("TEST_OUT_TRADE_NO"));

        verify(registrationRepository, never()).updatePayment(any());
        verify(stateMachine, never()).onPaid(any());
    }

    @Test
    @DisplayName("取消拒绝非本人订单")
    void cancel_rejectsOtherUsersOrder() {
        reg.setStatus(RegStatus.PENDING_VISIT.getCode());
        reg.setUserId(5L);
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);

        assertThrows(BizException.class, () -> service.cancel(10L));

        verify(registrationRepository, never()).updateRegistrationWithVersion(any());
        verify(sourceLockService, never()).release(any(), any());
    }

    @Test
    @DisplayName("取消待就诊挂号时模拟退款并释放占用号源")
    void cancel_paidRegistration_refundsAndReleasesSource() {
        reg.setStatus(RegStatus.PENDING_VISIT.getCode());
        payment.setStatus(PaymentStatus.SUCCESS.getCode());
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);
        when(registrationRepository.findPaymentByRegistrationId(10L)).thenReturn(payment);

        service.cancel(10L);

        verify(stateMachine).onCancelled(reg);
        assertEquals(PaymentStatus.REFUNDED.getCode(), payment.getStatus());
        assertNotNull(payment.getRefundTime());
        verify(registrationRepository).updatePayment(payment);
        verify(sourceLockService).release(1L, 100L);
        verify(eventPublisher).publishEvent(any(PaymentRefundedEvent.class));
    }

    @Test
    @DisplayName("取消待支付挂号时关闭支付单并释放锁定号源")
    void cancel_pendingPay_closesPaymentAndReleasesSource() {
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);
        when(registrationRepository.findPaymentByRegistrationId(10L)).thenReturn(payment);

        service.cancel(10L);

        verify(stateMachine).onCancelled(reg);
        assertEquals(PaymentStatus.CLOSED.getCode(), payment.getStatus());
        verify(registrationRepository).updatePayment(payment);
        verify(sourceLockService).release(1L, 100L);
        verify(eventPublisher, never()).publishEvent(any(PaymentRefundedEvent.class));
    }

    @Test
    @DisplayName("超时关单关闭支付单、释放号源并发布超时事件")
    void expirePendingPayment_closesOrderAndReleasesSource() {
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);
        when(registrationRepository.findPaymentByRegistrationId(10L)).thenReturn(payment);

        boolean expired = service.expirePendingPayment(10L);

        assertEquals(true, expired);
        verify(stateMachine).onCancelled(reg, CancelReason.PAYMENT_TIMEOUT);
        assertEquals(PaymentStatus.CLOSED.getCode(), payment.getStatus());
        verify(sourceLockService).release(1L, 100L);
        verify(eventPublisher).publishEvent(any(RegistrationTimedOutEvent.class));
    }

    @Test
    @DisplayName("挂号单乐观锁冲突时抛出业务异常")
    void pay_rejectsConcurrentStateChange() {
        when(registrationRepository.findPaymentByOutTradeNo("TEST_OUT_TRADE_NO")).thenReturn(payment);
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);
        Schedule schedule = new Schedule();
        schedule.setId(1L);
        schedule.setStatus(ScheduleStatus.NORMAL.getCode());
        when(registrationRepository.findSchedule(1L)).thenReturn(schedule);
        doThrow(BizException.of(409, "挂号单状态已变更，请重试"))
                .when(registrationRepository).updateRegistrationWithVersion(reg);

        assertThrows(BizException.class, () -> service.pay("TEST_OUT_TRADE_NO"));

        verify(eventPublisher, never()).publishEvent(any(PaymentSucceededEvent.class));
    }

    @Test
    @DisplayName("创建挂号时支付单号使用业务订单号")
    void create_paymentUsesOrderNo() {
        Schedule schedule = new Schedule();
        schedule.setId(1L);
        schedule.setDoctorId(1L);
        schedule.setStatus(0);
        schedule.setRegFee(new java.math.BigDecimal("20.00"));
        when(registrationRepository.findSchedule(1L)).thenReturn(schedule);
        when(sourceLockService.lock(1L)).thenReturn(100L);
        org.mockito.Mockito.doAnswer(invocation -> {
            Registration registration = invocation.getArgument(0);
            registration.setId(10L);
            return null;
        }).when(registrationRepository).insertRegistration(any(Registration.class));
        org.mockito.Mockito.doAnswer(invocation -> {
            Payment created = invocation.getArgument(0);
            created.setId(20L);
            return null;
        }).when(registrationRepository).insertPayment(any(Payment.class));

        CreateRegistrationCommand command = new CreateRegistrationCommand();
        command.setUserId(4L);
        command.setScheduleId(1L);
        command.setIdempotencyKey("idem-12345678901");
        Registration registration = service.create(command);

        assertNotNull(registration.getOrderNo());
        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(registrationRepository).insertPayment(captor.capture());
        assertEquals(registration.getOrderNo(), captor.getValue().getOutTradeNo());
    }

    @Test
    @DisplayName("相同幂等键重放时返回已有挂号单且不再扣减号源")
    void create_idempotentReplayReturnsExistingRegistration() {
        Registration existing = new Registration();
        existing.setId(99L);
        existing.setScheduleId(1L);
        existing.setUserId(4L);
        when(registrationRepository.findRegistrationByUserIdAndIdempotencyKey(
                4L, "idem-12345678901")).thenReturn(existing);

        CreateRegistrationCommand command = new CreateRegistrationCommand();
        command.setUserId(4L);
        command.setScheduleId(1L);
        command.setIdempotencyKey("idem-12345678901");

        Registration result = service.create(command);

        assertEquals(99L, result.getId());
        verify(sourceLockService, never()).lock(any());
        verify(registrationRepository, never()).insertRegistration(any());
    }

    @Test
    @DisplayName("同一患者同一排班已有有效预约时拒绝重复创建")
    void create_rejectsDuplicateActiveSchedule() {
        when(registrationRepository.findSchedule(1L)).thenReturn(normalSchedule());
        when(registrationRepository.findActiveByUserIdAndScheduleId(
                eq(4L), eq(1L), any())).thenReturn(new Registration());

        CreateRegistrationCommand command = new CreateRegistrationCommand();
        command.setUserId(4L);
        command.setScheduleId(1L);
        command.setIdempotencyKey("idem-12345678901");

        assertThrows(BizException.class, () -> service.create(command));
        verify(sourceLockService, never()).lock(any());
    }

    @Test
    @DisplayName("创建挂号缺少合法幂等键时返回 400")
    void create_requiresValidIdempotencyKey() {
        CreateRegistrationCommand command = new CreateRegistrationCommand();
        command.setUserId(4L);
        command.setScheduleId(1L);
        command.setIdempotencyKey("short");

        BizException exception = assertThrows(
                BizException.class, () -> service.create(command));
        assertEquals(400, exception.getCode());
        verify(registrationRepository, never()).findSchedule(any());
    }

    @Test
    @DisplayName("患者不能调用医生报到操作")
    void checkIn_rejectsPatient() {
        reg.setDoctorId(1L);
        reg.setStatus(RegStatus.PENDING_VISIT.getCode());
        when(registrationRepository.findRegistration(10L)).thenReturn(reg);
        when(currentUserProvider.currentUser())
                .thenReturn(new CurrentUser(4L, List.of("PATIENT"), null));

        assertThrows(BizException.class, () -> service.checkIn(10L));
        verify(stateMachine, never()).onCheckIn(any());
    }

    @Test
    @DisplayName("排班停诊：待就诊挂号单迁移为停诊取消")
    void stopBySchedule_transitionsPendingVisit() {
        reg.setId(21L);
        reg.setScheduleId(8L);
        reg.setStatus(RegStatus.PENDING_VISIT.getCode());
        when(registrationRepository.findPendingBySchedule(any(), any()))
                .thenReturn(java.util.List.of(reg));

        int count = service.stopBySchedule(8L);

        assertEquals(1, count);
        verify(stateMachine).onScheduleStopped(reg);
        verify(registrationRepository).updateRegistrationWithVersion(reg);
        verify(sourceLockService).invalidate(8L, 100L);
    }

    @Test
    @DisplayName("排班停诊：待支付挂号单按用户取消状态关闭并记录停诊原因")
    void stopBySchedule_cancelsPendingPay() {
        reg.setId(22L);
        reg.setScheduleId(8L);
        reg.setStatus(RegStatus.PENDING_PAY.getCode());
        when(registrationRepository.findPendingBySchedule(any(), any()))
                .thenReturn(java.util.List.of(reg));

        int count = service.stopBySchedule(8L);

        assertEquals(1, count);
        verify(stateMachine).onCancelled(reg, CancelReason.DOCTOR_STOPPED);
        verify(registrationRepository).updateRegistrationWithVersion(reg);
        verify(sourceLockService).invalidate(8L, 100L);
    }

    @Test
    @DisplayName("排班停诊：已支付挂号模拟退款并使号源失效")
    void stopBySchedule_refundsPaidRegistration() {
        reg.setId(23L);
        reg.setScheduleId(8L);
        reg.setStatus(RegStatus.PENDING_VISIT.getCode());
        payment.setStatus(PaymentStatus.SUCCESS.getCode());
        when(registrationRepository.findPendingBySchedule(any(), any()))
                .thenReturn(List.of(reg));
        when(registrationRepository.findPaymentByRegistrationId(23L)).thenReturn(payment);

        service.stopBySchedule(8L);

        assertEquals(PaymentStatus.REFUNDED.getCode(), payment.getStatus());
        verify(registrationRepository).updatePayment(payment);
        verify(sourceLockService).invalidate(8L, 100L);
        verify(eventPublisher).publishEvent(any(PaymentRefundedEvent.class));
    }

    private Schedule normalSchedule() {
        Schedule schedule = new Schedule();
        schedule.setId(1L);
        schedule.setDoctorId(1L);
        schedule.setStatus(ScheduleStatus.NORMAL.getCode());
        schedule.setRegFee(new BigDecimal("20.00"));
        return schedule;
    }
}
