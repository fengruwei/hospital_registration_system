package com.hospital.registration.schedule.application.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 排班号源余量视图。
 */
@Data
@AllArgsConstructor
public class ScheduleAvailabilityView {

    private Long scheduleId;

    private Integer totalNum;

    private Integer availableNum;
}
