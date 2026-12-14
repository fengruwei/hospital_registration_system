package com.hospital.registration.auth.infrastructure.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * JWT 防重放组件测试。
 */
@ExtendWith(MockitoExtension.class)
class JwtReplayGuardTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private JwtReplayGuard guard;

    @Test
    @DisplayName("同一 jti/tokenNonce/requestNonce 只能使用一次")
    void accept_rejectsDuplicateNonce() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(
                anyString(), eq("1"), eq(Duration.ofMinutes(5))))
                .thenReturn(true, false);

        assertTrue(guard.accept("jti-1", "token-nonce-1", "request-nonce-1"));
        assertFalse(guard.accept("jti-1", "token-nonce-1", "request-nonce-1"));
    }
}
