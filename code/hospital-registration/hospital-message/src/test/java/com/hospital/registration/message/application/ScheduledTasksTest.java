package com.hospital.registration.message.application;

import com.hospital.registration.auth.domain.model.SystemConfigKey;
import com.hospital.registration.auth.domain.repository.SystemConfigValueProvider;
import com.hospital.registration.common.enums.MessageType;
import com.hospital.registration.registration.application.RegistrationApplicationService;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.domain.repository.RegistrationTaskRepository;
import com.hospital.registration.registration.domain.service.RegistrationStateMachine;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.domain.repository.ScheduleQueryRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduledTasksTest {

    @Mock
    private RegistrationTaskRepository registrationTaskRepository;
    @Mock
    private ScheduleQueryRepository scheduleQueryRepository;
    @Mock
    private MessageApplicationService messageApplicationService;
    @Mock
    private RegistrationStateMachine stateMachine;
    @Mock
    private SystemConfigValueProvider systemConfigValueProvider;
    @Mock
    private RegistrationApplicationService registrationApplicationService;
    @Mock
    private MessageCompensationApplicationService compensationApplicationService;

    @InjectMocks
    private ScheduledTasks scheduledTasks;

    @Test
    @DisplayName("就诊提醒开启时为明日待就诊挂号单发送提醒")
    void remindTomorrow_sendsMessagesWhenEnabled() {
        Schedule schedule = schedule(8L, LocalDate.now().plusDays(1));
        Registration first = registration(10L, 4L, 8L);
        Registration second = registration(11L, 5L, 8L);
        when(systemConfigValueProvider.getBoolean(SystemConfigKey.VISIT_REMINDER_ENABLED))
                .thenReturn(true);
        when(scheduleQueryRepository.findByWorkDate(LocalDate.now().plusDays(1)))
                .thenReturn(List.of(schedule));
        when(registrationTaskRepository.findPendingVisitByScheduleIds(List.of(8L)))
                .thenReturn(List.of(first, second));

        scheduledTasks.remindTomorrow();

        verify(messageApplicationService).send(
                eq(4L), eq(MessageType.VISIT_REMIND), eq(10L), anyString(), anyString());
        verify(messageApplicationService).send(
                eq(5L), eq(MessageType.VISIT_REMIND), eq(11L), anyString(), anyString());
    }

    @Test
    @DisplayName("就诊提醒关闭时不查询排班也不发送消息")
    void remindTomorrow_skipsWhenDisabled() {
        when(systemConfigValueProvider.getBoolean(SystemConfigKey.VISIT_REMINDER_ENABLED))
                .thenReturn(false);

        scheduledTasks.remindTomorrow();

        verifyNoInteractions(scheduleQueryRepository, registrationTaskRepository,
                messageApplicationService);
    }

    @Test
    @DisplayName("超时关单逐单调用应用用例以关闭支付单和释放号源")
    void closeTimeoutOrders_expiresEachDueOrder() {
        Registration first = registration(10L, 4L, 8L);
        Registration second = registration(11L, 5L, 8L);
        when(systemConfigValueProvider.getInt(SystemConfigKey.PAYMENT_TIMEOUT_MINUTES))
                .thenReturn(15);
        when(registrationTaskRepository.findPendingPayCreatedBefore(any(LocalDateTime.class)))
                .thenReturn(List.of(first, second));
        when(registrationApplicationService.expirePendingPayment(10L)).thenReturn(true);
        when(registrationApplicationService.expirePendingPayment(11L)).thenReturn(false);

        scheduledTasks.closeTimeoutOrders();

        verify(registrationApplicationService).expirePendingPayment(10L);
        verify(registrationApplicationService).expirePendingPayment(11L);
    }

    @Test
    @DisplayName("爽约标记只处理就诊日已过去的待就诊挂号单")
    void markNoShow_onlyMarksPastSchedules() {
        Registration past = registration(10L, 4L, 8L);
        Registration today = registration(11L, 5L, 9L);
        when(registrationTaskRepository.findAllPendingVisit())
                .thenReturn(List.of(past, today));
        when(scheduleQueryRepository.findById(8L))
                .thenReturn(schedule(8L, LocalDate.now().minusDays(1)));
        when(scheduleQueryRepository.findById(9L))
                .thenReturn(schedule(9L, LocalDate.now()));

        scheduledTasks.markNoShow();

        verify(stateMachine).onNoShow(past);
        verify(registrationTaskRepository).updateStatusWithVersion(past);
        verify(stateMachine, never()).onNoShow(today);
        verify(registrationTaskRepository, never()).updateStatusWithVersion(today);
    }

    private Registration registration(Long id, Long userId, Long scheduleId) {
        Registration registration = new Registration();
        registration.setId(id);
        registration.setUserId(userId);
        registration.setScheduleId(scheduleId);
        return registration;
    }

    private Schedule schedule(Long id, LocalDate workDate) {
        Schedule schedule = new Schedule();
        schedule.setId(id);
        schedule.setWorkDate(workDate);
        return schedule;
    }
}
