package com.hospital.registration.auth.infrastructure.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * JWT 请求 nonce 防重放组件。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtReplayGuard {

    private static final String KEY_PREFIX = "jwt:replay:";
    private static final Duration REPLAY_TTL = Duration.ofMinutes(5);
    private static final long REDIS_COOLDOWN_MILLIS = 30_000L;
    private static final int LOCAL_CLEANUP_THRESHOLD = 10_000;

    private final StringRedisTemplate redisTemplate;

    private final Map<String, Long> localNonces = new ConcurrentHashMap<>();
    private volatile long redisUnavailableUntil;
    private volatile long lastWarningAt;

    /**
     * 接受一个请求 nonce；重复或非法请求返回 false。
     *
     * @param jti JWT 唯一标识
     * @param tokenNonce JWT 中的随机 nonce
     * @param requestNonce 请求头 X-Request-Nonce
     * @return 是否首次使用
     */
    public boolean accept(String jti, String tokenNonce, String requestNonce) {
        String key = KEY_PREFIX + jti + ":" + tokenNonce + ":" + requestNonce;
        if (isRedisAvailable()) {
            try {
                Boolean accepted = redisTemplate.opsForValue()
                        .setIfAbsent(key, "1", REPLAY_TTL);
                return Boolean.TRUE.equals(accepted);
            } catch (RuntimeException ex) {
                markRedisUnavailable(ex);
            }
        }
        return acceptLocally(key);
    }

    private boolean acceptLocally(String key) {
        long now = System.currentTimeMillis();
        long expireAt = now + REPLAY_TTL.toMillis();
        AtomicBoolean accepted = new AtomicBoolean(false);
        localNonces.compute(key, (ignored, existingExpireAt) -> {
            if (existingExpireAt == null || existingExpireAt <= now) {
                accepted.set(true);
                return expireAt;
            }
            return existingExpireAt;
        });
        if (localNonces.size() >= LOCAL_CLEANUP_THRESHOLD) {
            localNonces.entrySet().removeIf(entry -> entry.getValue() <= now);
        }
        return accepted.get();
    }

    private boolean isRedisAvailable() {
        return System.currentTimeMillis() >= redisUnavailableUntil;
    }

    private void markRedisUnavailable(RuntimeException ex) {
        long now = System.currentTimeMillis();
        redisUnavailableUntil = now + REDIS_COOLDOWN_MILLIS;
        if (now - lastWarningAt >= REDIS_COOLDOWN_MILLIS) {
            lastWarningAt = now;
            log.warn("Redis 防重放不可用，降级为本地 nonce 缓存: {}", ex.getMessage());
        }
    }
}
