package com.hospital.registration.registration.domain.service;

import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.infrastructure.mapper.SourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 号源锁定领域服务（防超约第一道防线 + DB 兜底）。
 *
 * <p>双层防护（详见运行视图 R5）：</p>
 * <ol>
 *   <li>Redis 原子 DECR：高并发下先扣缓存余量，扣完直接拒绝，防止打穿数据库；</li>
 *   <li>DB 唯一约束 (schedule_id, source_no)：数据库层兜底，保证同一号源只被占用一次。</li>
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class SourceLockService {

    private final StringRedisTemplate redisTemplate;
    private final SourceMapper sourceMapper;

    private static final String KEY_PREFIX = "schedule:source:";

    /**
     * 尝试锁定一个可用号源，返回号源 ID；无可用号源则抛异常。
     */
    public Long lock(Long scheduleId) {
        String key = KEY_PREFIX + scheduleId;
        // 懒初始化：若 Redis 无余量缓存，从数据库查询可用号源数并原子初始化
        if (Boolean.FALSE.equals(redisTemplate.hasKey(key))) {
            int available = sourceMapper.listAvailable(scheduleId).size();
            redisTemplate.opsForValue().setIfAbsent(key, String.valueOf(available), Duration.ofDays(7));
        }
        // 第一道防线：Redis 原子扣减余量
        Long remain = redisTemplate.opsForValue().decrement(key);
        if (remain == null || remain < 0) {
            // 扣成负数，回滚 +1，提示无号
            redisTemplate.opsForValue().increment(key);
            throw BizException.of(409, "号源已约满");
        }
        // 第二道防线：DB 原子锁定一个可用号源
        int affected = sourceMapper.lockOneAvailable(scheduleId);
        if (affected == 0) {
            // 数据库层无可用号源（缓存与 DB 不一致），回滚缓存
            redisTemplate.opsForValue().increment(key);
            throw BizException.of(409, "号源已约满");
        }
        // 锁定成功后，取回刚锁定的号源（status=1）
        return findLockedSource(scheduleId);
    }

    /**
     * 释放锁定（取消挂号时回退号源）。
     */
    public void release(Long scheduleId, Long sourceId) {
        // 号源置回可用
        var source = sourceMapper.selectById(sourceId);
        if (source != null) {
            source.setStatus(0);
            sourceMapper.updateById(source);
        }
        // 缓存余量 +1
        redisTemplate.opsForValue().increment(KEY_PREFIX + scheduleId);
    }

    private Long findLockedSource(Long scheduleId) {
        var list = sourceMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.hospital.registration.schedule.domain.entity.Source>()
                .eq(com.hospital.registration.schedule.domain.entity.Source::getScheduleId, scheduleId)
                .eq(com.hospital.registration.schedule.domain.entity.Source::getStatus, 1)
                .orderByDesc(com.hospital.registration.schedule.domain.entity.Source::getId)
                .last("LIMIT 1"));
        if (list == null || list.isEmpty()) {
            throw BizException.of(500, "号源锁定异常");
        }
        return list.get(0).getId();
    }

    /**
     * 初始化排班号源余量到 Redis（发布排班时调用）。
     */
    public void initCache(Long scheduleId, int totalNum) {
        redisTemplate.opsForValue().set(KEY_PREFIX + scheduleId, String.valueOf(totalNum), Duration.ofDays(7));
    }
}
