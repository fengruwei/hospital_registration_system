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
     * 原子锁定一个可用号源（乐观方式：WHERE status=0 保证只锁定一次）。
     * <p>返回受影响行数，0 表示无可用号源（号源已抢完）。</p>
     */
    @Update("UPDATE t_source SET status = 1 " +
            "WHERE schedule_id = #{scheduleId} AND status = 0 " +
            "ORDER BY source_no LIMIT 1")
    int lockOneAvailable(@Param("scheduleId") Long scheduleId);

    /** 查询排班下所有可用号源（按号源序号升序） */
    @Select("SELECT * FROM t_source WHERE schedule_id = #{scheduleId} AND status = 0 ORDER BY source_no")
    List<Source> listAvailable(@Param("scheduleId") Long scheduleId);
}
