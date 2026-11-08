package com.hospital.registration.schedule.domain.repository;

import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.schedule.domain.model.ScheduleAdminView;

import java.time.LocalDate;

/**
 * 管理员排班查询仓储接口。
 */
public interface ScheduleAdminRepository {

    PageResult<ScheduleAdminView> page(long pageNum, long pageSize,
                                       Long deptId, LocalDate workDate, Integer status);
}
