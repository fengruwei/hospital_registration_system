package com.hospital.registration.schedule.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.application.dto.PublishScheduleCommand;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.domain.entity.Source;
import com.hospital.registration.schedule.infrastructure.mapper.ScheduleMapper;
import com.hospital.registration.schedule.infrastructure.mapper.SourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 排班应用服务：发布排班、停诊处理、号源自动生成。
 * <p>排班发布时按 total_num 批量生成号源（C3 复杂度）。</p>
 */
@Service
@RequiredArgsConstructor
public class ScheduleApplicationService {

    private final ScheduleMapper scheduleMapper;
    private final SourceMapper sourceMapper;

    /**
     * 发布排班：创建排班并自动生成对应数量的可用号源。
     */
    @Transactional
    public Long publish(PublishScheduleCommand command) {
        // 校验：同一医生同一时段不能重复排班
        long exist = scheduleMapper.selectCount(new LambdaQueryWrapper<Schedule>()
                .eq(Schedule::getDoctorId, command.getDoctorId())
                .eq(Schedule::getWorkDate, command.getWorkDate())
                .eq(Schedule::getPeriod, command.getPeriod())
                .eq(Schedule::getStatus, 0));
        if (exist > 0) {
            throw BizException.of(409, "该医生此时段已有排班");
        }

        Schedule schedule = new Schedule();
        schedule.setDeptId(command.getDeptId());
        schedule.setDoctorId(command.getDoctorId());
        schedule.setWorkDate(command.getWorkDate());
        schedule.setPeriod(command.getPeriod());
        schedule.setTotalNum(command.getTotalNum());
        schedule.setRegFee(command.getRegFee());
        schedule.setStatus(0);
        scheduleMapper.insert(schedule);

        // 批量生成号源
        List<Source> sources = new ArrayList<>(command.getTotalNum());
        for (int i = 1; i <= command.getTotalNum(); i++) {
            Source source = new Source();
            source.setScheduleId(schedule.getId());
            source.setSourceNo(i);
            source.setStatus(0);
            sources.add(source);
        }
        sources.forEach(sourceMapper::insert);
        return schedule.getId();
    }

    /**
     * 停诊处理：置排班为停诊，已生成但未占用的号源置为失效。
     */
    @Transactional
    public void stop(Long scheduleId) {
        Schedule schedule = scheduleMapper.selectById(scheduleId);
        if (schedule == null) {
            throw BizException.of(404, "排班不存在");
        }
        schedule.setStatus(1);
        scheduleMapper.updateById(schedule);
        // 未占用的号源置为不可用（状态置为 2 占用态可避免被锁定，这里用 status=2 表示失效）
        sourceMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Source>()
                .eq(Source::getScheduleId, scheduleId)
                .eq(Source::getStatus, 0)
                .set(Source::getStatus, 2));
    }

    /**
     * 查询某科室某日期的排班列表（患者端号源查询入口）。
     */
    public List<Schedule> listByDeptAndDate(Long deptId, LocalDate workDate) {
        return scheduleMapper.listByDeptAndDate(deptId, workDate);
    }
}
