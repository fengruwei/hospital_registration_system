package com.hospital.registration.registration.domain.service;

import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.registration.domain.repository.SourceLockRepository;

/**
 * 号源锁定领域服务（防超约第一道防线 + DB 兜底）。
 *
 * <p>双层防护（详见运行视图 R5）：</p>
 * <ol>
 *   <li>Redis 原子 DECR：高并发下先扣缓存余量，扣完直接拒绝，防止打穿数据库；</li>
 *   <li>DB 唯一约束 (schedule_id, source_no)：数据库层兜底，保证同一号源只被占用一次。</li>
 * </ol>
 */
public class SourceLockService {

    private final SourceLockRepository sourceLockRepository;

    /**
     * 创建号源锁定领域服务。
     *
     * @param sourceLockRepository 号源锁仓储
     */
    public SourceLockService(SourceLockRepository sourceLockRepository) {
        this.sourceLockRepository = sourceLockRepository;
    }

    /**
     * 尝试锁定一个可用号源，返回号源 ID；无可用号源则抛异常。
     */
    public Long lock(Long scheduleId) {
        return sourceLockRepository.lockOneAvailable(scheduleId)
                .orElseThrow(() -> BizException.of(409, "号源已约满"));
    }

    /**
     * 释放锁定（取消挂号时回退号源）。
     */
    public void release(Long scheduleId, Long sourceId) {
        sourceLockRepository.release(scheduleId, sourceId);
    }

    /**
     * 支付成功后确认号源占用。
     *
     * @param scheduleId 排班 ID
     * @param sourceId 号源 ID
     */
    public void occupy(Long scheduleId, Long sourceId) {
        sourceLockRepository.occupy(scheduleId, sourceId);
    }

    /**
     * 排班停诊时使号源失效。
     *
     * @param scheduleId 排班 ID
     * @param sourceId 号源 ID
     */
    public void invalidate(Long scheduleId, Long sourceId) {
        sourceLockRepository.invalidate(scheduleId, sourceId);
    }

    /**
     * 初始化排班号源余量到 Redis（发布排班时调用）。
     */
    public void initCache(Long scheduleId, int totalNum) {
        sourceLockRepository.initCache(scheduleId, totalNum);
    }
}
