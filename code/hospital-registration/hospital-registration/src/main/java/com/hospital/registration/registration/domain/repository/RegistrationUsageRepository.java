package com.hospital.registration.registration.domain.repository;

/**
 * 排班挂号占用查询仓储。
 */
public interface RegistrationUsageRepository {

    /**
     * 统计排班下仍会阻止结构性修改的挂号单数量。
     *
     * @param scheduleId 排班 ID
     * @return 有效挂号单数量
     */
    long countBlockingByScheduleId(Long scheduleId);
}
