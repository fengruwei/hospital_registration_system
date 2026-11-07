package com.hospital.registration.schedule.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.schedule.domain.entity.Schedule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

/**
 * 排班 Mapper（基础设施层）。
 */
@Mapper
public interface ScheduleMapper extends BaseMapper<Schedule> {

    /** 查询某科室某日期的正常排班（联查医生与科室信息用于展示） */
    @Select("SELECT s.* FROM t_schedule s " +
            "WHERE s.dept_id = #{deptId} AND s.work_date = #{workDate} AND s.status = 0")
    List<Schedule> listByDeptAndDate(@Param("deptId") Long deptId, @Param("workDate") LocalDate workDate);

    /** 查询某医生某日期的排班 */
    @Select("SELECT * FROM t_schedule WHERE doctor_id = #{doctorId} AND work_date = #{workDate}")
    List<Schedule> listByDoctorAndDate(@Param("doctorId") Long doctorId, @Param("workDate") LocalDate workDate);
}
