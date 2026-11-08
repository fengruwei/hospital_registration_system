package com.hospital.registration.message.infrastructure.mapper;

import com.hospital.registration.message.domain.model.MessageCampaign;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 管理员公告 Mapper。
 */
@Mapper
public interface MessageCampaignMapper {

    @Select("""
            SELECT c.id, c.title, c.content, c.target_type, c.target_user_id,
                   u.real_name AS target_name, c.status, c.sender_id,
                   c.publish_time, c.create_time, c.update_time
            FROM t_message_campaign c
            LEFT JOIN t_user u ON c.target_user_id = u.id
            ORDER BY c.id DESC
            """)
    List<MessageCampaign> selectAll();

    @Select("""
            SELECT c.id, c.title, c.content, c.target_type, c.target_user_id,
                   u.real_name AS target_name, c.status, c.sender_id,
                   c.publish_time, c.create_time, c.update_time
            FROM t_message_campaign c
            LEFT JOIN t_user u ON c.target_user_id = u.id
            WHERE c.id = #{id}
            """)
    MessageCampaign selectById(@Param("id") Long id);

    @Insert("""
            INSERT INTO t_message_campaign
                (title, content, target_type, target_user_id, status, sender_id, publish_time)
            VALUES
                (#{title}, #{content}, #{targetType}, #{targetUserId}, #{status}, #{senderId}, #{publishTime})
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(MessageCampaign campaign);

    @Update("""
            UPDATE t_message_campaign
            SET title = #{title},
                content = #{content},
                target_type = #{targetType},
                target_user_id = #{targetUserId},
                status = #{status},
                publish_time = #{publishTime}
            WHERE id = #{id}
            """)
    int update(MessageCampaign campaign);
}
