package com.hospital.registration.schedule.domain.repository;

import com.hospital.registration.schedule.domain.entity.Schedule;

import java.time.LocalDate;
import java.util.List;

/**
 * 排班查询仓储。
 */
public interface ScheduleQueryRepository {

    Schedule findById(Long scheduleId);

    List<Schedule> findByWorkDate(LocalDate workDate);
}
