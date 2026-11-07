package com.hospital.registration.auth.infrastructure.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 医生档案 ID 查询 Mapper（基础设施层）。
 * <p>用于登录时为医生角色填充 doctorId，供行级数据权限过滤使用。
 * 直接查询 t_doctor 表，避免 auth 模块反向依赖 schedule 模块。</p>
 */
@Mapper
public interface DoctorIdMapper {

    /** 根据登录账号 user_id 查询医生档案 ID */
    @Select("SELECT id FROM t_doctor WHERE user_id = #{userId} LIMIT 1")
    Long selectDoctorIdByUserId(@Param("userId") Long userId);
}
