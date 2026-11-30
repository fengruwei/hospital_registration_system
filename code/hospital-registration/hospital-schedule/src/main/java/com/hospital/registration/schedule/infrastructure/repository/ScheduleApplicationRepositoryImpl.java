package com.hospital.registration.schedule.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.domain.entity.Source;
import com.hospital.registration.schedule.domain.repository.ScheduleApplicationRepository;
import com.hospital.registration.schedule.infrastructure.mapper.ScheduleMapper;
import com.hospital.registration.schedule.infrastructure.mapper.SourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * 排班维护仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class ScheduleApplicationRepositoryImpl implements ScheduleApplicationRepository {

    private final ScheduleMapper scheduleMapper;
    private final SourceMapper sourceMapper;

    @Override
    public Schedule findSchedule(Long scheduleId) {
        return scheduleMapper.selectById(scheduleId);
    }

    @Override
    public long countDoctorConflict(Long doctorId, LocalDate workDate, Integer period,
                                    Long excludeScheduleId, int normalStatus) {
        LambdaQueryWrapper<Schedule> wrapper = new LambdaQueryWrapper<Schedule>()
                .eq(Schedule::getDoctorId, doctorId)
                .eq(Schedule::getWorkDate, workDate)
                .eq(Schedule::getPeriod, period)
                .eq(Schedule::getStatus, normalStatus)
                .ne(excludeScheduleId != null, Schedule::getId, excludeScheduleId);
        Long count = scheduleMapper.selectCount(wrapper);
        return count == null ? 0 : count;
    }

    @Override
    public void insertSchedule(Schedule schedule) {
        scheduleMapper.insert(schedule);
    }

    @Override
    public void updateSchedule(Schedule schedule) {
        if (scheduleMapper.updateById(schedule) != 1) {
            throw BizException.of(409, "排班状态已变更，请重试");
        }
    }

    @Override
    public List<Schedule> listByDeptAndDate(Long deptId, LocalDate workDate) {
        return scheduleMapper.listByDeptAndDate(deptId, workDate);
    }

    @Override
    public List<Source> findSources(Long scheduleId) {
        return sourceMapper.selectList(new LambdaQueryWrapper<Source>()
                .eq(Source::getScheduleId, scheduleId)
                .orderByAsc(Source::getSourceNo));
    }

    @Override
    public void insertSource(Source source) {
        sourceMapper.insert(source);
    }

    @Override
    public void deleteSources(List<Long> sourceIds) {
        if (!sourceIds.isEmpty()) {
            sourceMapper.deleteBatchIds(sourceIds);
        }
    }

    @Override
    public void invalidateAvailableSources(Long scheduleId,
                                           int availableStatus, int invalidStatus) {
        sourceMapper.update(null, new LambdaUpdateWrapper<Source>()
                .eq(Source::getScheduleId, scheduleId)
                .eq(Source::getStatus, availableStatus)
                .set(Source::getStatus, invalidStatus));
    }

    @Override
    public int countAvailable(Long scheduleId, int availableStatus) {
        return sourceMapper.countAvailable(scheduleId, availableStatus);
    }

    @Override
    public List<Source> findAvailable(Long scheduleId, int availableStatus) {
        return sourceMapper.selectAvailable(scheduleId, availableStatus);
    }
}
