package com.hospital.registration.registration.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.registration.domain.entity.Registration;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 挂号单 Mapper（基础设施层）。
 * <p>状态更新通过显式 version 条件实现乐观锁。</p>
 */
@Mapper
public interface RegistrationMapper extends BaseMapper<Registration> {

    /**
     * 带版本号条件更新挂号单状态。
     *
     * @param registration 挂号单
     * @return 受影响行数
     */
    @Update("UPDATE t_registration " +
            "SET status = #{status}, cancel_reason = #{cancelReason}, " +
            "version = version + 1, update_time = NOW() " +
            "WHERE id = #{id} AND version = #{version}")
    int updateWithVersion(Registration registration);

    /**
     * 按患者和幂等键查询已有挂号单。
     *
     * @param userId 患者用户 ID
     * @param idempotencyKey 幂等键
     * @return 已存在的挂号单
     */
    @Select("""
            SELECT *
            FROM t_registration
            WHERE user_id = #{userId} AND idempotency_key = #{idempotencyKey}
            LIMIT 1
            """)
    Registration selectByIdempotencyKey(@Param("userId") Long userId,
                                        @Param("idempotencyKey") String idempotencyKey);

    /**
     * 统计排班下未取消的挂号单数量。
     *
     * @param scheduleId 排班 ID
     * @param cancelledStatus 已取消状态
     * @param cancelledStopStatus 停诊取消状态
     * @return 有效挂号单数量
     */
    @Select("""
            SELECT COUNT(*)
            FROM t_registration
            WHERE schedule_id = #{scheduleId}
              AND status NOT IN (#{cancelledStatus}, #{cancelledStopStatus})
            """)
    long countBlockingByScheduleId(@Param("scheduleId") Long scheduleId,
                                   @Param("cancelledStatus") int cancelledStatus,
                                   @Param("cancelledStopStatus") int cancelledStopStatus);

    /**
     * 查询因医生停诊而关闭的挂号单，供消息通知使用。
     *
     * @param scheduleId 排班 ID
     * @param cancelReason 取消原因
     * @param cancelledStatus 已取消状态
     * @param cancelledStopStatus 停诊取消状态
     * @return 待通知挂号单
     */
    @Select("""
            SELECT *
            FROM t_registration
            WHERE schedule_id = #{scheduleId}
              AND cancel_reason = #{cancelReason}
              AND status IN (#{cancelledStatus}, #{cancelledStopStatus})
            """)
    java.util.List<Registration> selectStoppedBySchedule(
            @Param("scheduleId") Long scheduleId,
            @Param("cancelReason") String cancelReason,
            @Param("cancelledStatus") int cancelledStatus,
            @Param("cancelledStopStatus") int cancelledStopStatus);
}
