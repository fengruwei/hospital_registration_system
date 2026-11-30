package com.hospital.registration.auth.infrastructure.repository;

import com.hospital.registration.auth.domain.repository.PasswordResetCodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Optional;

/**
 * 基于 Redis 的密码重置验证码仓储。
 */
@Repository
@RequiredArgsConstructor
public class RedisPasswordResetCodeRepository implements PasswordResetCodeRepository {

    private static final String KEY_PREFIX = "auth:password-reset:";

    private final StringRedisTemplate redisTemplate;

    @Override
    public void save(String username, String code, Duration ttl) {
        redisTemplate.opsForValue().set(KEY_PREFIX + username, code, ttl);
    }

    @Override
    public Optional<String> consume(String username) {
        return Optional.ofNullable(
                redisTemplate.opsForValue().getAndDelete(KEY_PREFIX + username));
    }
}
