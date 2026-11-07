package com.hospital.registration.registration.domain.service;

import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.domain.entity.Source;
import com.hospital.registration.schedule.infrastructure.mapper.SourceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * 号源锁定服务测试（防超约核心）。
 * <p>验证 Redis 扣减为 0 时拒绝、DB 无号源时回滚缓存。</p>
 */
@ExtendWith(MockitoExtension.class)
class SourceLockServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private SourceMapper sourceMapper;

    @InjectMocks
    private SourceLockService sourceLockService;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    @DisplayName("号源充足时成功锁定")
    void lock_success() {
        when(valueOperations.decrement(anyString())).thenReturn(9L);
        when(sourceMapper.lockOneAvailable(anyLong())).thenReturn(1);

        Source source = new Source();
        source.setId(100L);
        source.setStatus(1);
        source.setScheduleId(1L);
        when(sourceMapper.selectList(org.mockito.ArgumentMatchers.any()))
                .thenReturn(List.of(source));

        Long sourceId = sourceLockService.lock(1L);
        assertNotNull(sourceId);
    }

    @Test
    @DisplayName("Redis 余量为 0 时拒绝（第一道防线）")
    void lock_rejectWhenRedisEmpty() {
        when(valueOperations.decrement(anyString())).thenReturn(-1L);
        when(valueOperations.increment(anyString())).thenReturn(0L);

        assertThrows(BizException.class, () -> sourceLockService.lock(1L));
    }

    @Test
    @DisplayName("DB 无可用号源时回滚缓存（第二道防线）")
    void lock_rejectWhenDbEmpty() {
        when(valueOperations.decrement(anyString())).thenReturn(1L);
        when(sourceMapper.lockOneAvailable(anyLong())).thenReturn(0);
        when(valueOperations.increment(anyString())).thenReturn(2L);

        assertThrows(BizException.class, () -> sourceLockService.lock(1L));
    }
}
