package com.hospital.registration.registration.domain.repository;

import java.util.Optional;

/**
 * 号源锁定仓储接口。
 */
public interface SourceLockRepository {

    /**
     * 尝试锁定一个具体号源。
     *
     * @param scheduleId 排班 ID
     * @return 锁定的号源 ID，无可用号源时为空
     */
    Optional<Long> lockOneAvailable(Long scheduleId);

    /**
     * 释放已锁定号源。
     *
     * @param scheduleId 排班 ID
     * @param sourceId 号源 ID
     */
    void release(Long scheduleId, Long sourceId);

    /**
     * 将已锁定号源确认为已占用。
     *
     * @param scheduleId 排班 ID
     * @param sourceId 号源 ID
     */
    void occupy(Long scheduleId, Long sourceId);

    /**
     * 将已锁定或已占用号源置为失效（排班停诊使用）。
     *
     * @param scheduleId 排班 ID
     * @param sourceId 号源 ID
     */
    void invalidate(Long scheduleId, Long sourceId);

    /**
     * 初始化号源缓存余量。
     *
     * @param scheduleId 排班 ID
     * @param totalNum 号源总数
     */
    void initCache(Long scheduleId, int totalNum);
}
