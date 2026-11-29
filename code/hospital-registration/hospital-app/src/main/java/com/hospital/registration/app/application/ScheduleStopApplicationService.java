package com.hospital.registration.app.application;

import com.hospital.registration.registration.application.RegistrationApplicationService;
import com.hospital.registration.schedule.application.ScheduleApplicationService;
import com.hospital.registration.common.event.ScheduleStoppedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 停诊用例编排：同步更新排班与待就诊挂号单状态。
 */
@Service
@RequiredArgsConstructor
public class ScheduleStopApplicationService {

    private final ScheduleApplicationService scheduleApplicationService;
    private final RegistrationApplicationService registrationApplicationService;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 停诊并取消该排班下所有待就诊挂号单。
     *
     * @param scheduleId 排班 ID
     */
    @Transactional
    public void stop(Long scheduleId) {
        scheduleApplicationService.stop(scheduleId);
        registrationApplicationService.stopBySchedule(scheduleId);
        eventPublisher.publishEvent(new ScheduleStoppedEvent(scheduleId));
    }
}
