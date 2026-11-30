package com.hospital.registration.schedule.domain.repository;

import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.domain.entity.Source;

import java.time.LocalDate;
import java.util.List;

/**
 * 排班维护与号源查询仓储。
 */
public interface ScheduleApplicationRepository {

    Schedule findSchedule(Long scheduleId);

    long countDoctorConflict(Long doctorId, LocalDate workDate, Integer period,
                             Long excludeScheduleId, int normalStatus);

    void insertSchedule(Schedule schedule);

    void updateSchedule(Schedule schedule);

    List<Schedule> listByDeptAndDate(Long deptId, LocalDate workDate);

    List<Source> findSources(Long scheduleId);

    void insertSource(Source source);

    void deleteSources(List<Long> sourceIds);

    void invalidateAvailableSources(Long scheduleId, int availableStatus, int invalidStatus);

    int countAvailable(Long scheduleId, int availableStatus);

    List<Source> findAvailable(Long scheduleId, int availableStatus);
}
