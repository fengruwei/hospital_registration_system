package com.hospital.registration.schedule.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.domain.repository.ScheduleQueryRepository;
import com.hospital.registration.schedule.infrastructure.mapper.ScheduleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * 排班查询仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class ScheduleQueryRepositoryImpl implements ScheduleQueryRepository {

    private final ScheduleMapper scheduleMapper;

    @Override
    public Schedule findById(Long scheduleId) {
        return scheduleMapper.selectById(scheduleId);
    }

    @Override
    public List<Schedule> findByWorkDate(LocalDate workDate) {
        return scheduleMapper.selectList(new LambdaQueryWrapper<Schedule>()
                .eq(Schedule::getWorkDate, workDate));
    }
}
