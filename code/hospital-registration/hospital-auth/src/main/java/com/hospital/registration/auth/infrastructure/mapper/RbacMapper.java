package com.hospital.registration.auth.infrastructure.mapper;

import com.hospital.registration.auth.domain.entity.Permission;
import com.hospital.registration.auth.domain.entity.Role;
import com.hospital.registration.auth.domain.model.RbacUserView;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * RBAC 配置 Mapper。
 */
@Mapper
public interface RbacMapper {

    @Select("SELECT * FROM t_role ORDER BY id")
    List<Role> selectRoles();

    @Select("SELECT * FROM t_permission ORDER BY parent_id, id")
    List<Permission> selectPermissions();

    @Select("""
            SELECT id, username, real_name, user_type, status
            FROM t_user
            WHERE (#{keyword} IS NULL OR #{keyword} = ''
                   OR username LIKE CONCAT('%', #{keyword}, '%')
                   OR real_name LIKE CONCAT('%', #{keyword}, '%'))
            ORDER BY id DESC
            """)
    List<RbacUserView> selectUsers(@Param("keyword") String keyword);

    @Select("SELECT role_id FROM t_user_role WHERE user_id = #{userId} ORDER BY role_id")
    List<Long> selectRoleIdsByUserId(@Param("userId") Long userId);

    @Select("SELECT perm_id FROM t_role_permission WHERE role_id = #{roleId} ORDER BY perm_id")
    List<Long> selectPermissionIdsByRoleId(@Param("roleId") Long roleId);

    @Select("SELECT id FROM t_role WHERE role_code = #{roleCode} LIMIT 1")
    Long selectRoleIdByCode(@Param("roleCode") String roleCode);

    @Select("SELECT id FROM t_permission WHERE perm_code = #{permCode} LIMIT 1")
    Long selectPermissionIdByCode(@Param("permCode") String permCode);

    @Select("""
            <script>
            SELECT COUNT(*) FROM t_user
            WHERE id IN
            <foreach collection="userIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    int countUsersByIds(@Param("userIds") List<Long> userIds);

    @Select("""
            <script>
            SELECT COUNT(*) FROM t_role
            WHERE id IN
            <foreach collection="roleIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    int countRolesByIds(@Param("roleIds") List<Long> roleIds);

    @Select("""
            <script>
            SELECT COUNT(*) FROM t_permission
            WHERE id IN
            <foreach collection="permissionIds" item="id" open="(" separator="," close=")">
                #{id}
            </foreach>
            </script>
            """)
    int countPermissionsByIds(@Param("permissionIds") List<Long> permissionIds);

    @Delete("DELETE FROM t_user_role WHERE user_id = #{userId}")
    int deleteUserRoles(@Param("userId") Long userId);

    @Insert("""
            <script>
            INSERT INTO t_user_role (user_id, role_id) VALUES
            <foreach collection="roleIds" item="roleId" separator=",">
                (#{userId}, #{roleId})
            </foreach>
            </script>
            """)
    int insertUserRoles(@Param("userId") Long userId, @Param("roleIds") List<Long> roleIds);

    @Delete("DELETE FROM t_role_permission WHERE role_id = #{roleId}")
    int deleteRolePermissions(@Param("roleId") Long roleId);

    @Insert("""
            <script>
            INSERT INTO t_role_permission (role_id, perm_id) VALUES
            <foreach collection="permissionIds" item="permissionId" separator=",">
                (#{roleId}, #{permissionId})
            </foreach>
            </script>
            """)
    int insertRolePermissions(@Param("roleId") Long roleId,
                              @Param("permissionIds") List<Long> permissionIds);
}
