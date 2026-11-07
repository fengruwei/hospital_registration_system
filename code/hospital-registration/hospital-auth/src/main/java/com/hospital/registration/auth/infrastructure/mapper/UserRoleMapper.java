package com.hospital.registration.auth.infrastructure.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户-角色关联 Mapper（基础设施层）。
 */
@Mapper
public interface UserRoleMapper {

    /** 根据角色编码查询角色 ID */
    @Select("SELECT id FROM t_role WHERE role_code = #{roleCode} LIMIT 1")
    Long selectRoleIdByCode(@Param("roleCode") String roleCode);

    /** 绑定用户角色 */
    @Insert("INSERT INTO t_user_role (user_id, role_id) VALUES (#{userId}, #{roleId})")
    int insert(@Param("userId") Long userId, @Param("roleId") Long roleId);
}
