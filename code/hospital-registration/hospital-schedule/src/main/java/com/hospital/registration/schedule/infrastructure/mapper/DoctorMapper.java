package com.hospital.registration.schedule.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.schedule.domain.entity.Doctor;
import com.hospital.registration.schedule.domain.model.DoctorAdminView;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 医生档案 Mapper（基础设施层）。
 */
@Mapper
public interface DoctorMapper extends BaseMapper<Doctor> {

    /**
     * 按主键查询医生档案（排除非表字段 real_name）。
     *
     * @param id 医生 ID
     * @return 医生档案
     */
    @Select("""
            SELECT id, user_id, dept_id, title, specialty, introduction,
                   status, create_time, update_time
            FROM t_doctor
            WHERE id = #{id}
            """)
    Doctor selectDoctorById(@Param("id") Long id);

    /**
     * 按登录用户 ID 查询医生档案。
     *
     * @param userId 登录用户 ID
     * @return 医生档案
     */
    @Select("SELECT * FROM t_doctor WHERE user_id = #{userId} LIMIT 1")
    Doctor selectByUserId(@Param("userId") Long userId);

    /** 联查医生姓名（t_user.real_name） */
    @Select("SELECT d.*, u.real_name AS real_name FROM t_doctor d " +
            "JOIN t_user u ON d.user_id = u.id " +
            "WHERE d.status = 1 " +
            "AND (#{deptId} IS NULL OR d.dept_id = #{deptId})")
    List<Doctor> selectWithRealName(@Param("deptId") Long deptId);

    /** 管理员医生列表（包含停用医生） */
    @Select("""
            SELECT d.id, d.user_id, u.username, u.real_name AS real_name, u.phone,
                   d.dept_id, dept.dept_name AS dept_name, d.title, d.specialty,
                   d.introduction, d.status, d.create_time, d.update_time
            FROM t_doctor d
            JOIN t_user u ON d.user_id = u.id
            JOIN t_dept dept ON d.dept_id = dept.id
            WHERE (#{deptId} IS NULL OR d.dept_id = #{deptId})
              AND (#{keyword} IS NULL OR #{keyword} = ''
                   OR u.username LIKE CONCAT('%', #{keyword}, '%')
                   OR u.real_name LIKE CONCAT('%', #{keyword}, '%'))
            ORDER BY d.id DESC
            """)
    List<DoctorAdminView> selectAdminList(@Param("deptId") Long deptId,
                                          @Param("keyword") String keyword);
}
