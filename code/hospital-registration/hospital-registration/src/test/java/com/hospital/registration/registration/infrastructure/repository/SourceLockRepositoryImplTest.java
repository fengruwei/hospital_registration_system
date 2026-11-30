package com.hospital.registration.registration.infrastructure.repository;

import com.hospital.registration.common.enums.SourceStatus;
import com.hospital.registration.schedule.infrastructure.mapper.SourceMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Redis 故障下的号源锁降级测试。
 */
class SourceLockRepositoryImplTest {

    @Test
    @DisplayName("Redis 不可用时回退 MySQL 行锁并返回具体号源")
    void redisFailure_fallsBackToDatabaseRowLock() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        SourceMapper sourceMapper = mock(SourceMapper.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.decrement(anyString()))
                .thenThrow(new RedisConnectionFailureException("redis down"));
        when(sourceMapper.selectAvailableIdForUpdate(
                1L, SourceStatus.AVAILABLE.getCode())).thenReturn(100L);
        when(sourceMapper.lockById(
                100L, SourceStatus.AVAILABLE.getCode(), SourceStatus.LOCKED.getCode()))
                .thenReturn(1);

        SourceLockRepositoryImpl repository =
                new SourceLockRepositoryImpl(redisTemplate, sourceMapper);

        Optional<Long> sourceId = repository.lockOneAvailable(1L);

        assertEquals(Optional.of(100L), sourceId);
        verify(sourceMapper).lockById(
                100L, SourceStatus.AVAILABLE.getCode(), SourceStatus.LOCKED.getCode());
        assertTrue(sourceId.isPresent());
    }
}
