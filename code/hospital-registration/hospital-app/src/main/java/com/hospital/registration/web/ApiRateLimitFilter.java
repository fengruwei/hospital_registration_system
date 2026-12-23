package com.hospital.registration.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.registration.common.api.Result;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * API 限流过滤器，Redis 不可用时回退到本地固定窗口计数。
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
@RequiredArgsConstructor
public class ApiRateLimitFilter extends OncePerRequestFilter {

    private static final long REDIS_COOLDOWN_MILLIS = 30_000L;
    private static final int FALLBACK_CLEANUP_THRESHOLD = 10_000;

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private final Map<String, LocalWindow> localWindows = new ConcurrentHashMap<>();
    private volatile long redisUnavailableUntil;
    private volatile long lastWarningAt;

    @Value("${app.rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${app.rate-limit.requests-per-second:100}")
    private int requestsPerSecond;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !enabled || !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        String clientIp = resolveClientIp(request);
        long epochSecond = Instant.now().getEpochSecond();
        String key = clientIp + ":" + request.getMethod() + ":"
                + request.getRequestURI() + ":" + epochSecond;

        boolean allowed = isRedisAvailable()
                ? allowByRedis(key)
                : allowByLocalFallback(key, epochSecond);
        if (!allowed) {
            response.setStatus(429);
            response.setCharacterEncoding("UTF-8");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", "1");
            objectMapper.writeValue(
                    response.getWriter(),
                    Result.failure(429, "请求过于频繁，请稍后再试"));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean allowByRedis(String key) {
        String redisKey = "rate:api:" + key;
        try {
            Long count = redisTemplate.opsForValue().increment(redisKey);
            if (count != null && count == 1L) {
                redisTemplate.expire(redisKey, Duration.ofSeconds(2));
            }
            return count != null && count <= requestsPerSecond;
        } catch (RuntimeException ex) {
            markRedisUnavailable(ex);
            return allowByLocalFallback(key, Instant.now().getEpochSecond());
        }
    }

    private boolean allowByLocalFallback(String key, long epochSecond) {
        LocalWindow window = localWindows.compute(key, (ignored, current) -> {
            if (current == null || current.epochSecond != epochSecond) {
                return new LocalWindow(epochSecond, 1);
            }
            return new LocalWindow(epochSecond, current.count + 1);
        });
        cleanFallbackIfNeeded(epochSecond);
        return window.count <= requestsPerSecond;
    }

    private boolean isRedisAvailable() {
        return System.currentTimeMillis() >= redisUnavailableUntil;
    }

    private void markRedisUnavailable(RuntimeException ex) {
        long now = System.currentTimeMillis();
        redisUnavailableUntil = now + REDIS_COOLDOWN_MILLIS;
        if (now - lastWarningAt >= REDIS_COOLDOWN_MILLIS) {
            lastWarningAt = now;
            log.warn("Redis 限流不可用，切换本地限流: {}", ex.getMessage());
        }
    }

    private void cleanFallbackIfNeeded(long epochSecond) {
        if (localWindows.size() < FALLBACK_CLEANUP_THRESHOLD) {
            return;
        }
        localWindows.entrySet().removeIf(
                entry -> entry.getValue().epochSecond < epochSecond - 60);
    }

    private String resolveClientIp(HttpServletRequest request) {
        // Nginx 以 $remote_addr 覆写 X-Real-IP，优先使用该值，避免客户端伪造代理头绕过限流。
        String realIp = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(realIp)) {
            return realIp.trim();
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private record LocalWindow(long epochSecond, int count) {
    }
}
