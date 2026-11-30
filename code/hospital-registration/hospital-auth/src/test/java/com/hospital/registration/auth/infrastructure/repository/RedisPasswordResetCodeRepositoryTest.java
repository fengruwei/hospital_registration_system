package com.hospital.registration.auth.infrastructure.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Redis 密码重置验证码仓储测试。
 */
@ExtendWith(MockitoExtension.class)
class RedisPasswordResetCodeRepositoryTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private RedisPasswordResetCodeRepository repository;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    @DisplayName("验证码按账号和 TTL 写入 Redis")
    void save_writesCodeWithTtl() {
        repository.save("patient_zhang", "123456", Duration.ofMinutes(5));

        verify(valueOperations).set(
                "auth:password-reset:patient_zhang",
                "123456",
                Duration.ofMinutes(5));
    }

    @Test
    @DisplayName("消费验证码使用原子读取并删除")
    void consume_usesAtomicGetAndDelete() {
        when(valueOperations.getAndDelete("auth:password-reset:patient_zhang"))
                .thenReturn("123456");

        Optional<String> code = repository.consume("patient_zhang");

        assertEquals(Optional.of("123456"), code);
    }
}
