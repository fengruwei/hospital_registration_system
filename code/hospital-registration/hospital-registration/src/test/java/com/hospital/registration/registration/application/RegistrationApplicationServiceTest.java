package com.hospital.registration.registration.application;

import com.hospital.registration.common.enums.PaymentStatus;
import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.common.enums.CancelReason;
import com.hospital.registration.common.enums.ScheduleStatus;
import com.hospital.registration.common.event.PaymentSucceededEvent;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.auth.infrastructure.security.LoginUser;
import com.hospital.registration.auth.infrastructure.security.UserContext;
import com.hospital.registration.registration.application.dto.CreateRegistrationCommand;
import com.hospital.registration.registration.domain.entity.Payment;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.domain.repository.RegistrationUsageRepository;
import com.hospital.registration.registration.domain.service.RegistrationStateMachine;
import com.hospital.registration.registration.domain.service.SourceLockService;
import com.hospital.registration.registration.infrastructure.mapper.PaymentMapper;
import com.hospital.registration.registration.infrastructure.mapper.RegistrationMapper;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.infrastructure.mapper.ScheduleMapper;
import com.hospital.registration.schedule.infrastructure.mapper.SourceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 挂号应用服务测试（支付幂等）。
 */
@ExtendWith(MockitoExtension.class)
class RegistrationApplicationServiceTest {

    @Mock
    private RegistrationMapper registrationMapper;

    @Mock
    private PaymentMapper paymentMapper;

    @Mock
    private ScheduleMapper scheduleMapper;

    @Mock
    private SourceMapper sourceMapper;

    @Mock
    private SourceLockService sourceLockService;

    @Mock
    private RegistrationStateMachine stateMachine;

    @Mock
    private RegistrationUsageRepository registrationUsageRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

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
        reg.setScheduleId(1L);
        reg.setStatus(RegStatus.PENDING_PAY.getCode());
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    @DisplayName("支付成功：待支付 → 待就诊")
    void pay_success() {
        when(paymentMapper.selectOne(any())).thenReturn(payment);
        when(registrationMapper.selectById(10L)).thenReturn(reg);
        Schedule schedule = new Schedule();
        schedule.setId(1L);
        schedule.setStatus(ScheduleStatus.NORMAL.getCode());
        when(scheduleMapper.selectById(1L)).thenReturn(schedule);

        service.pay("TEST_OUT_TRADE_NO");

        assertEquals(PaymentStatus.SUCCESS.getCode(), payment.getStatus());
        verify(stateMachine).onPaid(reg);
        verify(registrationMapper).updateById(reg);
        verify(eventPublisher).publishEvent(any(PaymentSucceededEvent.class));
    }

    @Test
    @DisplayName("排班停诊后拒绝支付")
    void pay_rejectsStoppedSchedule() {
        when(paymentMapper.selectOne(any())).thenReturn(payment);
        when(registrationMapper.selectById(10L)).thenReturn(reg);
        Schedule schedule = new Schedule();
        schedule.setId(1L);
        schedule.setStatus(ScheduleStatus.STOPPED.getCode());
        when(scheduleMapper.selectById(1L)).thenReturn(schedule);

        assertThrows(BizException.class, () -> service.pay("TEST_OUT_TRADE_NO"));
        verify(paymentMapper, never()).updateById(any());
        verify(stateMachine, never()).onPaid(any());
    }

    @Test
    @DisplayName("支付幂等：重复回调直接返回，不重复流转")
    void pay_idempotent() {
        // 支付单已成功
        payment.setStatus(PaymentStatus.SUCCESS.getCode());
        when(paymentMapper.selectOne(any())).thenReturn(payment);

        service.pay("TEST_OUT_TRADE_NO");

        // 不应再次流转状态机
        verify(stateMachine, never()).onPaid(any());
        verify(registrationMapper, never()).updateById(any());
    }

    @Test
    @DisplayName("创建挂号时支付单号使用业务订单号")
    void create_paymentUsesOrderNo() {
        Schedule schedule = new Schedule();
        schedule.setId(1L);
        schedule.setDoctorId(1L);
        schedule.setStatus(0);
        schedule.setRegFee(new java.math.BigDecimal("20.00"));
        when(scheduleMapper.selectById(1L)).thenReturn(schedule);
        when(sourceLockService.lock(1L)).thenReturn(100L);
        when(registrationMapper.insert(any(Registration.class))).thenAnswer(invocation -> {
            Registration registration = invocation.getArgument(0);
            registration.setId(10L);
            return 1;
        });
        org.mockito.Mockito.doAnswer(invocation -> {
            Payment created = invocation.getArgument(0);
            created.setId(20L);
            return 1;
        }).when(paymentMapper).insert(any(Payment.class));

        CreateRegistrationCommand command = new CreateRegistrationCommand();
        command.setScheduleId(1L);
        Registration registration = service.create(command);

        assertNotNull(registration.getOrderNo());
        ArgumentCaptor<Payment> captor = ArgumentCaptor.forClass(Payment.class);
        verify(paymentMapper).insert(captor.capture());
        assertEquals(registration.getOrderNo(), captor.getValue().getOutTradeNo());
    }

    @Test
    @DisplayName("患者不能调用医生报到操作")
    void checkIn_rejectsPatient() {
        reg.setDoctorId(1L);
        reg.setStatus(RegStatus.PENDING_VISIT.getCode());
        when(registrationMapper.selectById(10L)).thenReturn(reg);
        LoginUser patient = new LoginUser();
        patient.setUserId(4L);
        patient.setRoles(java.util.List.of("PATIENT"));
        UserContext.set(patient);

        assertThrows(BizException.class, () -> service.checkIn(10L));
        verify(stateMachine, never()).onCheckIn(any());
    }

    @Test
    @DisplayName("排班停诊：待就诊挂号单迁移为停诊取消")
    void stopBySchedule_transitionsPendingVisit() {
        reg.setId(21L);
        reg.setScheduleId(8L);
        reg.setStatus(RegStatus.PENDING_VISIT.getCode());
        when(registrationMapper.selectList(any()))
                .thenReturn(java.util.List.of(reg));

        int count = service.stopBySchedule(8L);

        assertEquals(1, count);
        verify(stateMachine).onScheduleStopped(reg);
        verify(registrationMapper).updateById(reg);
    }

    @Test
    @DisplayName("排班停诊：待支付挂号单按用户取消状态关闭并记录停诊原因")
    void stopBySchedule_cancelsPendingPay() {
        reg.setId(22L);
        reg.setScheduleId(8L);
        reg.setStatus(RegStatus.PENDING_PAY.getCode());
        when(registrationMapper.selectList(any()))
                .thenReturn(java.util.List.of(reg));

        int count = service.stopBySchedule(8L);

        assertEquals(1, count);
        verify(stateMachine).onCancelled(reg, CancelReason.DOCTOR_STOPPED);
        verify(registrationMapper).updateById(reg);
    }
}
