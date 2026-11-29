package com.hospital.registration.registration.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.registration.domain.entity.Registration;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 挂号单 Mapper（基础设施层）。
 * <p>乐观锁通过实体上的 @Version 字段由 MyBatis-Plus 自动处理。</p>
 */
@Mapper
public interface RegistrationMapper extends BaseMapper<Registration> {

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
