package com.hospital.registration.app.application;

import com.hospital.registration.registration.application.RegistrationApplicationService;
import com.hospital.registration.schedule.application.ScheduleApplicationService;
import com.hospital.registration.common.event.ScheduleStoppedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

/**
 * 停诊用例编排测试。
 */
@ExtendWith(MockitoExtension.class)
class ScheduleStopApplicationServiceTest {

    @Mock
    private ScheduleApplicationService scheduleApplicationService;

    @Mock
    private RegistrationApplicationService registrationApplicationService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ScheduleStopApplicationService service;

    @Test
    @DisplayName("停诊时同时更新排班和待就诊挂号单")
    void stop_updatesScheduleAndRegistrations() {
        service.stop(8L);

        verify(scheduleApplicationService).stop(8L);
        verify(registrationApplicationService).stopBySchedule(8L);
        verify(eventPublisher).publishEvent(any(ScheduleStoppedEvent.class));
    }
}
