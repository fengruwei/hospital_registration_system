package com.hospital.registration.schedule.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.schedule.domain.entity.Source;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 号源 Mapper（基础设施层）。
 */
@Mapper
public interface SourceMapper extends BaseMapper<Source> {

    /**
     * 锁定并返回一个具体可用号源 ID。
     * <p>SKIP LOCKED 使并发事务直接选择其他未锁定行，避免排队等待。</p>
     *
     * @param scheduleId 排班 ID
     * @param availableStatus 可用状态
     * @return 号源 ID，无可用号源时返回 null
     */
    @Select("SELECT id FROM t_source " +
            "WHERE schedule_id = #{scheduleId} AND status = #{availableStatus} " +
            "ORDER BY source_no LIMIT 1 FOR UPDATE SKIP LOCKED")
    Long selectAvailableIdForUpdate(@Param("scheduleId") Long scheduleId,
                                    @Param("availableStatus") Integer availableStatus);

    /**
     * 按具体号源 ID 原子锁定。
     *
     * @param sourceId 号源 ID
     * @param availableStatus 可用状态
     * @param lockedStatus 锁定状态
     * @return 受影响行数
     */
    @Update("UPDATE t_source SET status = #{lockedStatus} " +
            "WHERE id = #{sourceId} AND status = #{availableStatus}")
    int lockById(@Param("sourceId") Long sourceId,
                 @Param("availableStatus") Integer availableStatus,
                 @Param("lockedStatus") Integer lockedStatus);

    /**
     * 将已锁定号源确认为已占用。
     *
     * @param sourceId 号源 ID
     * @param lockedStatus 锁定状态
     * @param occupiedStatus 占用状态
     * @return 受影响行数
     */
    @Update("UPDATE t_source SET status = #{occupiedStatus} " +
            "WHERE id = #{sourceId} AND status = #{lockedStatus}")
    int occupyLockedById(@Param("sourceId") Long sourceId,
                         @Param("lockedStatus") Integer lockedStatus,
                         @Param("occupiedStatus") Integer occupiedStatus);

    /**
     * 按具体号源 ID 原子释放。
     *
     * @param sourceId 号源 ID
     * @param availableStatus 可用状态
     * @param lockedStatus 锁定状态
     * @param occupiedStatus 占用状态
     * @return 受影响行数
     */
    @Update("UPDATE t_source SET status = #{availableStatus} " +
            "WHERE id = #{sourceId} AND status IN (#{lockedStatus}, #{occupiedStatus})")
    int releaseById(@Param("sourceId") Long sourceId,
                    @Param("availableStatus") Integer availableStatus,
                    @Param("lockedStatus") Integer lockedStatus,
                    @Param("occupiedStatus") Integer occupiedStatus);

    /**
     * 将可用、锁定或占用号源置为失效。
     *
     * @param sourceId 号源 ID
     * @param invalidStatus 失效状态
     * @param availableStatus 可用状态
     * @param lockedStatus 锁定状态
     * @param occupiedStatus 占用状态
     * @return 受影响行数
     */
    @Update("UPDATE t_source SET status = #{invalidStatus} " +
            "WHERE id = #{sourceId} " +
            "AND status IN (#{availableStatus}, #{lockedStatus}, #{occupiedStatus})")
    int invalidateById(@Param("sourceId") Long sourceId,
                       @Param("invalidStatus") Integer invalidStatus,
                       @Param("availableStatus") Integer availableStatus,
                       @Param("lockedStatus") Integer lockedStatus,
                       @Param("occupiedStatus") Integer occupiedStatus);

    /**
     * 查询排班下可用号源数量。
     *
     * @param scheduleId 排班 ID
     * @param availableStatus 可用状态
     * @return 可用号源数量
     */
    @Select("SELECT COUNT(*) FROM t_source " +
            "WHERE schedule_id = #{scheduleId} AND status = #{availableStatus}")
    int countAvailable(@Param("scheduleId") Long scheduleId,
                       @Param("availableStatus") Integer availableStatus);

    /**
     * 查询排班下可用号源详情。
     *
     * @param scheduleId 排班 ID
     * @param availableStatus 可用状态
     * @return 可用号源列表
     */
    @Select("SELECT * FROM t_source " +
            "WHERE schedule_id = #{scheduleId} AND status = #{availableStatus} " +
            "ORDER BY source_no")
    List<Source> selectAvailable(@Param("scheduleId") Long scheduleId,
                                 @Param("availableStatus") Integer availableStatus);
}
