package com.hospital.registration.schedule.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.schedule.domain.entity.Dept;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.domain.model.DoctorAdminView;
import com.hospital.registration.schedule.domain.model.ScheduleAdminView;
import com.hospital.registration.schedule.domain.repository.ScheduleAdminRepository;
import com.hospital.registration.schedule.infrastructure.mapper.DeptMapper;
import com.hospital.registration.schedule.infrastructure.mapper.DoctorMapper;
import com.hospital.registration.schedule.infrastructure.mapper.ScheduleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 管理员排班仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class ScheduleAdminRepositoryImpl implements ScheduleAdminRepository {

    private final ScheduleMapper scheduleMapper;
    private final DeptMapper deptMapper;
    private final DoctorMapper doctorMapper;

    @Override
    public PageResult<ScheduleAdminView> page(long pageNum, long pageSize,
                                              Long deptId, LocalDate workDate, Integer status) {
        LambdaQueryWrapper<Schedule> wrapper = new LambdaQueryWrapper<>();
        if (deptId != null) {
            wrapper.eq(Schedule::getDeptId, deptId);
        }
        if (workDate != null) {
            wrapper.eq(Schedule::getWorkDate, workDate);
        }
        if (status != null) {
            wrapper.eq(Schedule::getStatus, status);
        }
        wrapper.orderByDesc(Schedule::getWorkDate)
                .orderByDesc(Schedule::getPeriod)
                .orderByDesc(Schedule::getId);

        Page<Schedule> page = scheduleMapper.selectPage(
                new Page<>(pageNum, pageSize), wrapper);

        Map<Long, Dept> deptMap = deptMapper.selectList(null).stream()
                .collect(Collectors.toMap(Dept::getId, Function.identity()));
        Map<Long, DoctorAdminView> doctorMap = doctorMapper.selectAdminList(null, null).stream()
                .collect(Collectors.toMap(DoctorAdminView::getId, Function.identity()));

        List<ScheduleAdminView> records = page.getRecords().stream()
                .map(schedule -> toView(schedule, deptMap, doctorMap))
                .toList();
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private ScheduleAdminView toView(Schedule schedule,
                                     Map<Long, Dept> deptMap,
                                     Map<Long, DoctorAdminView> doctorMap) {
        ScheduleAdminView view = new ScheduleAdminView();
        view.setId(schedule.getId());
        view.setDeptId(schedule.getDeptId());
        view.setDeptName(deptMap.containsKey(schedule.getDeptId())
                ? deptMap.get(schedule.getDeptId()).getDeptName() : "");
        view.setDoctorId(schedule.getDoctorId());
        DoctorAdminView doctor = doctorMap.get(schedule.getDoctorId());
        view.setDoctorName(doctor == null ? "" : doctor.getRealName());
        view.setWorkDate(schedule.getWorkDate());
        view.setPeriod(schedule.getPeriod());
        view.setTotalNum(schedule.getTotalNum());
        view.setRegFee(schedule.getRegFee());
        view.setStatus(schedule.getStatus());
        view.setCreateTime(schedule.getCreateTime());
        return view;
    }
}
