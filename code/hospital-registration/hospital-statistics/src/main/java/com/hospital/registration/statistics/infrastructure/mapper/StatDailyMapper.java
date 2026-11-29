package com.hospital.registration.statistics.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.statistics.domain.entity.StatDaily;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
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
    @Select("SELECT d.dept_name AS name, COALESCE(SUM(sd.reg_count), 0) AS value " +
            "FROM t_stat_daily sd " +
            "JOIN t_dept d ON sd.dept_id = d.id " +
            "WHERE sd.stat_date >= #{start} AND sd.stat_date < #{end} " +
            "GROUP BY d.id, d.dept_name ORDER BY value DESC")
    List<Map<String, Object>> countByDept(@Param("start") LocalDate start, @Param("end") LocalDate end);

    /**
     * 按医生统计接诊工作量（聚合查询）。
     */
    @Select("SELECT doc.id AS doctor_id, u.real_name AS name, " +
            "COALESCE(SUM(sd.visit_count), 0) AS value " +
            "FROM t_stat_daily sd " +
            "JOIN t_doctor doc ON sd.doctor_id = doc.id " +
            "JOIN t_user u ON doc.user_id = u.id " +
            "WHERE sd.stat_date >= #{start} AND sd.stat_date < #{end} " +
            "GROUP BY doc.id, u.real_name ORDER BY value DESC")
    List<Map<String, Object>> countByDoctor(@Param("start") LocalDate start, @Param("end") LocalDate end);

    /**
     * 爽约率统计：爽约数 / 总挂号数。
     */
    @Select("SELECT COALESCE(SUM(no_show_count), 0) AS no_show, " +
            "COALESCE(SUM(reg_count), 0) AS total " +
            "FROM t_stat_daily " +
            "WHERE stat_date >= #{start} AND stat_date < #{end}")
    Map<String, Object> noShowRate(@Param("start") LocalDate start, @Param("end") LocalDate end);

    /**
     * 挂号收入统计：已完成 + 已报到 + 待就诊的挂号费总额。
     */
    @Select("SELECT COALESCE(SUM(income), 0) AS income " +
            "FROM t_stat_daily " +
            "WHERE stat_date >= #{start} AND stat_date < #{end}")
    Map<String, Object> income(@Param("start") LocalDate start, @Param("end") LocalDate end);

    /**
     * 判断统计区间是否已有数据。
     *
     * @param start 开始日期，包含
     * @param end 结束日期，不包含
     * @return 数据行数
     */
    @Select("SELECT COUNT(*) FROM t_stat_daily " +
            "WHERE stat_date >= #{start} AND stat_date < #{end}")
    long countRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    /**
     * 删除统计区间，供重新汇总使用。
     *
     * @param start 开始日期，包含
     * @param end 结束日期，不包含
     * @return 删除行数
     */
    @Delete("DELETE FROM t_stat_daily " +
            "WHERE stat_date >= #{start} AND stat_date < #{end}")
    int deleteRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

    /**
     * 按排班日期重新生成统计区间数据。
     *
     * @param start 开始日期，包含
     * @param end 结束日期，不包含
     * @return 插入行数
     */
    @Insert("""
            <script>
            INSERT INTO t_stat_daily
                (stat_date, dept_id, doctor_id, reg_count, visit_count,
                 cancel_count, no_show_count, income)
            SELECT s.work_date, s.dept_id, r.doctor_id,
                   SUM(CASE WHEN r.status IN (1,2,3,6) THEN 1 ELSE 0 END) AS reg_count,
                   SUM(CASE WHEN r.status IN (2,3) THEN 1 ELSE 0 END) AS visit_count,
                   SUM(CASE WHEN r.status IN (4,5) THEN 1 ELSE 0 END) AS cancel_count,
                   SUM(CASE WHEN r.status = 6 THEN 1 ELSE 0 END) AS no_show_count,
                   COALESCE(SUM(CASE WHEN r.status IN (1,2,3)
                                     THEN r.amount ELSE 0 END), 0) AS income
            FROM t_registration r
            JOIN t_schedule s ON r.schedule_id = s.id
            WHERE s.work_date &gt;= #{startDate} AND s.work_date &lt; #{endDate}
            GROUP BY s.work_date, s.dept_id, r.doctor_id
            </script>
            """)
    int rebuildRange(@Param("startDate") LocalDate start, @Param("endDate") LocalDate end);
}
