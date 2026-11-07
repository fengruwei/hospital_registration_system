package com.hospital.registration.auth.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.auth.domain.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 用户 Mapper（基础设施层）。
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    /** 查询用户的角色编码列表 */
    @Select("SELECT r.role_code FROM t_role r " +
            "JOIN t_user_role ur ON r.id = ur.role_id " +
            "WHERE ur.user_id = #{userId}")
    List<String> selectRoleCodesByUserId(@Param("userId") Long userId);

    /** 查询用户的权限编码列表 */
    @Select("SELECT DISTINCT p.perm_code FROM t_permission p " +
            "JOIN t_role_permission rp ON p.id = rp.perm_id " +
            "JOIN t_user_role ur ON rp.role_id = ur.role_id " +
            "WHERE ur.user_id = #{userId}")
    List<String> selectPermCodesByUserId(@Param("userId") Long userId);
}
