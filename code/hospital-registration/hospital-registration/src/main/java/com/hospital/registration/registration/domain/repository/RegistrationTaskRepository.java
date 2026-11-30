package com.hospital.registration.registration.domain.repository;

import com.hospital.registration.registration.domain.entity.Registration;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 后台任务和消息查询所需的挂号单仓储。
 */
public interface RegistrationTaskRepository {

    List<Registration> findPendingVisitByScheduleIds(List<Long> scheduleIds);

    List<Registration> findPendingPayCreatedBefore(LocalDateTime deadline);

    List<Registration> findAllPendingVisit();

    List<Registration> findStoppedBySchedule(Long scheduleId, String cancelReason,
                                             int cancelledStatus, int cancelledStopStatus);

    void updateStatusWithVersion(Registration registration);
}
