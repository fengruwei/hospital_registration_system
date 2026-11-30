package com.hospital.registration.schedule.application;

import com.hospital.registration.common.enums.ScheduleStatus;
import com.hospital.registration.common.enums.SourceStatus;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.application.dto.PublishScheduleCommand;
import com.hospital.registration.schedule.application.dto.ScheduleAvailabilityView;
import com.hospital.registration.schedule.application.dto.ScheduleUpdateCommand;
import com.hospital.registration.schedule.application.dto.SourceView;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.domain.entity.Source;
import com.hospital.registration.schedule.domain.repository.ScheduleApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 排班应用服务：发布排班、停诊处理、号源自动生成。
 * <p>排班发布时按 total_num 批量生成号源（C3 复杂度）。</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ScheduleApplicationService {

    private static final String SOURCE_CACHE_PREFIX = "schedule:source:";

    private final ScheduleApplicationRepository scheduleRepository;
    private final StringRedisTemplate redisTemplate;

    /**
     * 发布排班：创建排班并自动生成对应数量的可用号源。
     */
    @Transactional
    public Long publish(PublishScheduleCommand command) {
        // 校验：同一医生同一时段不能重复排班
        long exist = scheduleRepository.countDoctorConflict(
                command.getDoctorId(), command.getWorkDate(), command.getPeriod(),
                null, ScheduleStatus.NORMAL.getCode());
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
        schedule.setStatus(ScheduleStatus.NORMAL.getCode());
        scheduleRepository.insertSchedule(schedule);

        // 批量生成号源
        List<Source> sources = new ArrayList<>(command.getTotalNum());
        for (int i = 1; i <= command.getTotalNum(); i++) {
            Source source = new Source();
            source.setScheduleId(schedule.getId());
            source.setSourceNo(i);
            source.setStatus(SourceStatus.AVAILABLE.getCode());
            sources.add(source);
        }
        sources.forEach(scheduleRepository::insertSource);
        return schedule.getId();
    }

    /**
     * 停诊处理：置排班为停诊，已生成但未占用的号源置为失效。
     */
    @Transactional
    public void stop(Long scheduleId) {
        Schedule schedule = scheduleRepository.findSchedule(scheduleId);
        if (schedule == null) {
            throw BizException.of(404, "排班不存在");
        }
        schedule.setStatus(ScheduleStatus.STOPPED.getCode());
        scheduleRepository.updateSchedule(schedule);
        // 未占用的号源置为不可用（状态置为 2 占用态可避免被锁定，这里用 status=2 表示失效）
        scheduleRepository.invalidateAvailableSources(
                scheduleId,
                SourceStatus.AVAILABLE.getCode(),
                SourceStatus.OCCUPIED.getCode());
        evictSourceCache(scheduleId);
    }

    /**
     * 修改排班，并按挂号占用情况维护号源。
     *
     * @param scheduleId 排班 ID
     * @param command 修改命令
     * @param hasBlockingRegistrations 是否存在有效挂号
     */
    @Transactional
    public void update(Long scheduleId, ScheduleUpdateCommand command,
                       boolean hasBlockingRegistrations) {
        Schedule schedule = scheduleRepository.findSchedule(scheduleId);
        if (schedule == null) {
            throw BizException.of(404, "排班不存在");
        }
        if (!Objects.equals(schedule.getStatus(), ScheduleStatus.NORMAL.getCode())) {
            throw BizException.of(409, "仅正常状态的排班允许修改");
        }
        if (hasBlockingRegistrations) {
            requireStructureUnchanged(schedule, command);
            if (command.getTotalNum() < schedule.getTotalNum()) {
                throw BizException.of(409, "已有有效挂号时仅允许扩容或保持号源数");
            }
        }

        long conflict = scheduleRepository.countDoctorConflict(
                command.getDoctorId(), command.getWorkDate(), command.getPeriod(),
                scheduleId, ScheduleStatus.NORMAL.getCode());
        if (conflict > 0) {
            throw BizException.of(409, "该医生此日期时段已有排班");
        }

        int previousTotal = schedule.getTotalNum();
        schedule.setDeptId(command.getDeptId());
        schedule.setDoctorId(command.getDoctorId());
        schedule.setWorkDate(command.getWorkDate());
        schedule.setPeriod(command.getPeriod());
        schedule.setTotalNum(command.getTotalNum());
        schedule.setRegFee(command.getRegFee());
        scheduleRepository.updateSchedule(schedule);

        syncSources(scheduleId, previousTotal, command.getTotalNum(), hasBlockingRegistrations);
        evictSourceCache(scheduleId);
    }

    /**
     * 查询某科室某日期的排班列表（患者端号源查询入口）。
     */
    public List<Schedule> listByDeptAndDate(Long deptId, LocalDate workDate) {
        return scheduleRepository.listByDeptAndDate(deptId, workDate);
    }

    /**
     * 查询排班可用号源余量。
     *
     * @param scheduleId 排班 ID
     * @return 号源余量
     */
    public ScheduleAvailabilityView availability(Long scheduleId) {
        Schedule schedule = requireSchedule(scheduleId);
        int available = scheduleRepository.countAvailable(
                scheduleId, SourceStatus.AVAILABLE.getCode());
        return new ScheduleAvailabilityView(
                schedule.getId(), schedule.getTotalNum(), available);
    }

    /**
     * 查询排班可用号源详情。
     *
     * @param scheduleId 排班 ID
     * @return 可用号源列表
     */
    public List<SourceView> availableSources(Long scheduleId) {
        requireSchedule(scheduleId);
        return scheduleRepository.findAvailable(
                        scheduleId, SourceStatus.AVAILABLE.getCode())
                .stream()
                .map(source -> new SourceView(
                        source.getId(), source.getSourceNo(), source.getStatus()))
                .toList();
    }

    private Schedule requireSchedule(Long scheduleId) {
        Schedule schedule = scheduleRepository.findSchedule(scheduleId);
        if (schedule == null) {
            throw BizException.of(404, "排班不存在");
        }
        return schedule;
    }

    private void requireStructureUnchanged(Schedule schedule, ScheduleUpdateCommand command) {
        if (!Objects.equals(schedule.getDeptId(), command.getDeptId())
                || !Objects.equals(schedule.getDoctorId(), command.getDoctorId())
                || !Objects.equals(schedule.getWorkDate(), command.getWorkDate())
                || !Objects.equals(schedule.getPeriod(), command.getPeriod())) {
            throw BizException.of(409,
                    "已有有效挂号时禁止修改科室、医生、日期和时段");
        }
    }

    private void syncSources(Long scheduleId, int previousTotal, int newTotal,
                             boolean hasBlockingRegistrations) {
        List<Source> sources = scheduleRepository.findSources(scheduleId);
        Set<Integer> existingNumbers = new HashSet<>();
        sources.forEach(source -> existingNumbers.add(source.getSourceNo()));

        if (newTotal > previousTotal) {
            for (int sourceNo = 1; sourceNo <= newTotal; sourceNo++) {
                if (!existingNumbers.contains(sourceNo)) {
                    insertSource(scheduleId, sourceNo);
                }
            }
            return;
        }
        if (newTotal < previousTotal) {
            if (hasBlockingRegistrations) {
                throw BizException.of(409, "已有有效挂号时禁止缩减号源");
            }
            List<Source> removable = sources.stream()
                    .filter(source -> source.getSourceNo() > newTotal)
                    .toList();
            boolean occupied = removable.stream()
                    .anyMatch(source -> !Objects.equals(
                            source.getStatus(), SourceStatus.AVAILABLE.getCode()));
            if (occupied) {
                throw BizException.of(409, "待删除号源中存在已占用号源");
            }
            if (!removable.isEmpty()) {
                scheduleRepository.deleteSources(
                        removable.stream().map(Source::getId).toList());
            }
        }
    }

    private void insertSource(Long scheduleId, int sourceNo) {
        Source source = new Source();
        source.setScheduleId(scheduleId);
        source.setSourceNo(sourceNo);
        source.setStatus(SourceStatus.AVAILABLE.getCode());
        scheduleRepository.insertSource(source);
    }

    private void evictSourceCache(Long scheduleId) {
        try {
            redisTemplate.delete(SOURCE_CACHE_PREFIX + scheduleId);
        } catch (RuntimeException ex) {
            log.warn("清除排班号源缓存失败 scheduleId={}: {}", scheduleId, ex.getMessage());
        }
    }

}
