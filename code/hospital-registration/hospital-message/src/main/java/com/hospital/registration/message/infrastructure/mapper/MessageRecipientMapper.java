package com.hospital.registration.message.infrastructure.mapper;

import com.hospital.registration.message.domain.model.MessageTargetView;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 公告收件人查询 Mapper。
 */
@Mapper
public interface MessageRecipientMapper {

    @Select("""
            SELECT u.id, u.username, u.real_name
            FROM t_user u
            JOIN t_user_role ur ON ur.user_id = u.id
            JOIN t_role r ON r.id = ur.role_id
            WHERE r.role_code = 'PATIENT' AND u.status = 1
            ORDER BY u.id
            """)
    List<MessageTargetView> selectActivePatients();

    @Select("""
            SELECT DISTINCT u.id, u.username, u.real_name
            FROM t_user u
            JOIN t_user_role ur ON ur.user_id = u.id
            JOIN t_role r ON r.id = ur.role_id
            JOIN t_doctor d ON d.user_id = u.id
            WHERE r.role_code = 'DOCTOR' AND u.status = 1 AND d.status = 1
            ORDER BY u.id
            """)
    List<MessageTargetView> selectActiveDoctors();

    @Select("""
            SELECT COUNT(1)
            FROM t_user u
            JOIN t_user_role ur ON ur.user_id = u.id
            JOIN t_role r ON r.id = ur.role_id
            WHERE u.id = #{userId} AND r.role_code = 'PATIENT' AND u.status = 1
            """)
    int countActivePatient(@Param("userId") Long userId);

    @Select("""
            SELECT COUNT(1)
            FROM t_user u
            JOIN t_user_role ur ON ur.user_id = u.id
            JOIN t_role r ON r.id = ur.role_id
            JOIN t_doctor d ON d.user_id = u.id
            WHERE u.id = #{userId} AND r.role_code = 'DOCTOR'
              AND u.status = 1 AND d.status = 1
            """)
    int countActiveDoctor(@Param("userId") Long userId);

    @Delete("DELETE FROM t_message WHERE biz_type = 3 AND biz_id = #{campaignId}")
    int deleteRecipients(@Param("campaignId") Long campaignId);
}
