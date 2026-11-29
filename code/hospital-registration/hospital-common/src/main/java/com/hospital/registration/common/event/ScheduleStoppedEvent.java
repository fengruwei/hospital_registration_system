package com.hospital.registration.common.event;

/**
 * 排班停诊完成后发布的领域事件。
 */
public class ScheduleStoppedEvent {

    private final Long scheduleId;

    public ScheduleStoppedEvent(Long scheduleId) {
        this.scheduleId = scheduleId;
    }

    public Long getScheduleId() {
        return scheduleId;
    }
}
