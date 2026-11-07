package com.hospital.registration.statistics.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.statistics.domain.entity.StatDaily;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 日统计 Mapper（基础设施层，含聚合查询）。
 */
@Mapper
public interface StatDailyMapper extends BaseMapper<StatDaily> {

    /**
     * 按科室统计挂号量（聚合查询，禁止 for 循环查库）。
     */
    @Select("SELECT d.dept_name AS name, COUNT(r.id) AS value " +
            "FROM t_registration r " +
            "JOIN t_schedule s ON r.schedule_id = s.id " +
            "JOIN t_dept d ON s.dept_id = d.id " +
            "WHERE r.status IN (1,2,3) " +
            "AND r.create_time >= #{start} AND r.create_time < #{end} " +
            "GROUP BY d.id, d.dept_name ORDER BY value DESC")
    List<Map<String, Object>> countByDept(@Param("start") LocalDate start, @Param("end") LocalDate end);

    /**
     * 按医生统计接诊工作量（聚合查询）。
     */
    @Select("SELECT doc.id AS doctor_id, u.real_name AS name, COUNT(r.id) AS value " +
            "FROM t_registration r " +
            "JOIN t_doctor doc ON r.doctor_id = doc.id " +
            "JOIN t_user u ON doc.user_id = u.id " +
            "WHERE r.status IN (2,3) " +
            "AND r.create_time >= #{start} AND r.create_time < #{end} " +
            "GROUP BY doc.id, u.real_name ORDER BY value DESC")
    List<Map<String, Object>> countByDoctor(@Param("start") LocalDate start, @Param("end") LocalDate end);

    /**
     * 爽约率统计：爽约数 / 总挂号数。
     */
    @Select("SELECT " +
            "SUM(CASE WHEN status = 6 THEN 1 ELSE 0 END) AS no_show, " +
            "COUNT(*) AS total " +
            "FROM t_registration " +
            "WHERE create_time >= #{start} AND create_time < #{end}")
    Map<String, Object> noShowRate(@Param("start") LocalDate start, @Param("end") LocalDate end);

    /**
     * 挂号收入统计：已完成 + 已报到 + 待就诊的挂号费总额。
     */
    @Select("SELECT COALESCE(SUM(amount), 0) AS income " +
            "FROM t_registration " +
            "WHERE status IN (1,2,3) " +
            "AND create_time >= #{start} AND create_time < #{end}")
    Map<String, Object> income(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
