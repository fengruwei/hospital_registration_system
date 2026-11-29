package com.hospital.registration.message.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.message.domain.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 站内消息 Mapper（基础设施层）。
 */
@Mapper
public interface MessageMapper extends BaseMapper<Message> {

    /**
     * 按业务唯一键幂等写入消息。
     *
     * @param message 消息
     * @return 受影响行数
     */
    @Insert("""
            INSERT IGNORE INTO t_message
                (user_id, biz_type, biz_id, title, content, read_flag)
            VALUES
                (#{userId}, #{bizType}, #{bizId}, #{title}, #{content}, #{readFlag})
            """)
    int insertIfAbsent(Message message);

    /**
     * 仅更新当前用户自己的消息。
     *
     * @param messageId 消息 ID
     * @param userId 当前用户 ID
     * @return 受影响行数
     */
    @Update("""
            UPDATE t_message
            SET read_flag = 1
            WHERE id = #{messageId} AND user_id = #{userId}
            """)
    int markRead(@Param("messageId") Long messageId,
                 @Param("userId") Long userId);
}
