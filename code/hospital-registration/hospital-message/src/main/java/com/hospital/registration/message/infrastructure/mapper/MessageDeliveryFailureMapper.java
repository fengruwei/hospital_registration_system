package com.hospital.registration.message.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.message.domain.entity.MessageDeliveryFailure;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息投递失败补偿 Mapper。
 */
@Mapper
public interface MessageDeliveryFailureMapper extends BaseMapper<MessageDeliveryFailure> {

    @Insert("""
            INSERT INTO t_message_delivery_failure
                (event_type, payload, retry_count, status, next_retry_at, last_error)
            VALUES
                (#{eventType}, #{payload}, 0, 0, #{nextRetryAt}, #{lastError})
            """)
    int insertFailure(@Param("eventType") String eventType,
                      @Param("payload") String payload,
                      @Param("nextRetryAt") LocalDateTime nextRetryAt,
                      @Param("lastError") String lastError);

    @Select("""
            SELECT *
            FROM t_message_delivery_failure
            WHERE status = 0 AND next_retry_at <= #{now}
            ORDER BY next_retry_at, id
            LIMIT #{limit}
            """)
    List<MessageDeliveryFailure> selectDue(@Param("now") LocalDateTime now,
                                           @Param("limit") int limit);

    @Update("""
            UPDATE t_message_delivery_failure
            SET status = 1, update_time = NOW()
            WHERE id = #{id}
            """)
    int updateSuccess(@Param("id") Long id);

    @Update("""
            UPDATE t_message_delivery_failure
            SET retry_count = #{retryCount}, next_retry_at = #{nextRetryAt},
                last_error = #{lastError}, update_time = NOW()
            WHERE id = #{id} AND status = 0
            """)
    int updateRetry(@Param("id") Long id,
                    @Param("retryCount") int retryCount,
                    @Param("nextRetryAt") LocalDateTime nextRetryAt,
                    @Param("lastError") String lastError);

    @Update("""
            UPDATE t_message_delivery_failure
            SET status = 2, last_error = #{lastError}, update_time = NOW()
            WHERE id = #{id} AND status = 0
            """)
    int updateDead(@Param("id") Long id, @Param("lastError") String lastError);
}
