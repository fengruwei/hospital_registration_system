package com.hospital.registration.schedule.application;

import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.schedule.domain.model.ScheduleAdminView;
import com.hospital.registration.schedule.domain.repository.ScheduleAdminRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * 管理员排班查询应用服务。
 */
@Service
@RequiredArgsConstructor
public class ScheduleAdminApplicationService {

    private final ScheduleAdminRepository scheduleAdminRepository;

    /**
     * 分页查询全部排班，按日期倒序、时段倒序排列。
     */
    public PageResult<ScheduleAdminView> page(long pageNum, long pageSize,
                                              Long deptId, LocalDate workDate, Integer status) {
        return scheduleAdminRepository.page(pageNum, pageSize, deptId, workDate, status);
    }
}
