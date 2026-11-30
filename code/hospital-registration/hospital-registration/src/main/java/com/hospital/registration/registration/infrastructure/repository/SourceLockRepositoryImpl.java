package com.hospital.registration.registration.infrastructure.repository;

import com.hospital.registration.common.enums.SourceStatus;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.registration.domain.repository.SourceLockRepository;
import com.hospital.registration.schedule.infrastructure.mapper.SourceMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.util.Optional;

/**
 * 基于 Redis 与 MySQL 行锁的号源锁定实现。
 */
@Repository
@RequiredArgsConstructor
@Slf4j
public class SourceLockRepositoryImpl implements SourceLockRepository {

    private static final String KEY_PREFIX = "schedule:source:";
    private static final Duration CACHE_TTL = Duration.ofDays(7);
    private static final long REDIS_COOLDOWN_MILLIS = 30_000L;

    private final StringRedisTemplate redisTemplate;
    private final SourceMapper sourceMapper;

    private volatile long redisUnavailableUntil;
    private volatile long lastWarningAt;

    @Override
    public Optional<Long> lockOneAvailable(Long scheduleId) {
        String cacheKey = KEY_PREFIX + scheduleId;
        CacheDecision cacheDecision = tryDecrementCache(scheduleId, cacheKey);
        if (cacheDecision == CacheDecision.EXHAUSTED) {
            return Optional.empty();
        }
        boolean cacheUsed = cacheDecision == CacheDecision.ACQUIRED;

        try {
            Long sourceId = sourceMapper.selectAvailableIdForUpdate(
                    scheduleId, SourceStatus.AVAILABLE.getCode());
            if (sourceId == null) {
                if (cacheUsed) {
                    incrementCacheSafely(cacheKey);
                }
                return Optional.empty();
            }

            int affected = sourceMapper.lockById(
                    sourceId,
                    SourceStatus.AVAILABLE.getCode(),
                    SourceStatus.LOCKED.getCode());
            if (affected != 1) {
                throw BizException.of(409, "号源锁定冲突，请重试");
            }

            if (cacheUsed) {
                registerRollbackCompensation(cacheKey);
            }
            return Optional.of(sourceId);
        } catch (RuntimeException ex) {
            if (cacheUsed) {
                incrementCacheSafely(cacheKey);
            }
            throw ex;
        }
    }

    @Override
    public void release(Long scheduleId, Long sourceId) {
        int affected = sourceMapper.releaseLockedById(
                sourceId,
                SourceStatus.AVAILABLE.getCode(),
                SourceStatus.LOCKED.getCode());
        if (affected != 1) {
            throw BizException.of(409, "号源状态已变更，无法释放");
        }
        if (isRedisAvailable()) {
            registerCommitCacheIncrement(scheduleId);
        }
    }

    @Override
    public void initCache(Long scheduleId, int totalNum) {
        if (!isRedisAvailable()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(
                    KEY_PREFIX + scheduleId,
                    String.valueOf(totalNum),
                    CACHE_TTL);
        } catch (RuntimeException ex) {
            markRedisUnavailable(ex);
        }
    }

    private CacheDecision tryDecrementCache(Long scheduleId, String cacheKey) {
        if (!isRedisAvailable()) {
            return CacheDecision.UNAVAILABLE;
        }
        try {
            ensureCache(scheduleId, cacheKey);
            Long remain = redisTemplate.opsForValue().decrement(cacheKey);
            if (remain == null || remain < 0) {
                redisTemplate.opsForValue().increment(cacheKey);
                return CacheDecision.EXHAUSTED;
            }
            return CacheDecision.ACQUIRED;
        } catch (RuntimeException ex) {
            markRedisUnavailable(ex);
            return CacheDecision.UNAVAILABLE;
        }
    }

    private void ensureCache(Long scheduleId, String cacheKey) {
        if (Boolean.TRUE.equals(redisTemplate.hasKey(cacheKey))) {
            return;
        }
        int available = sourceMapper.countAvailable(
                scheduleId, SourceStatus.AVAILABLE.getCode());
        redisTemplate.opsForValue().setIfAbsent(cacheKey, String.valueOf(available), CACHE_TTL);
    }

    private void registerRollbackCompensation(String cacheKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    incrementCacheSafely(cacheKey);
                }
            }
        });
    }

    private void registerCommitCacheIncrement(Long scheduleId) {
        String cacheKey = KEY_PREFIX + scheduleId;
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            incrementCacheSafely(cacheKey);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                incrementCacheSafely(cacheKey);
            }
        });
    }

    private void incrementCacheSafely(String cacheKey) {
        if (!isRedisAvailable()) {
            return;
        }
        try {
            redisTemplate.opsForValue().increment(cacheKey);
        } catch (RuntimeException ex) {
            markRedisUnavailable(ex);
        }
    }

    private boolean isRedisAvailable() {
        return System.currentTimeMillis() >= redisUnavailableUntil;
    }

    private void markRedisUnavailable(RuntimeException ex) {
        long now = System.currentTimeMillis();
        redisUnavailableUntil = now + REDIS_COOLDOWN_MILLIS;
        if (now - lastWarningAt >= REDIS_COOLDOWN_MILLIS) {
            lastWarningAt = now;
            log.warn("Redis 号源缓存不可用，降级为 MySQL 行锁: {}", ex.getMessage());
        }
    }

    private enum CacheDecision {
        ACQUIRED,
        EXHAUSTED,
        UNAVAILABLE
    }
}
