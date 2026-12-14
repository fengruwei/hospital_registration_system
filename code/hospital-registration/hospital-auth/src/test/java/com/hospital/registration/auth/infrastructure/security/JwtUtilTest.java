package com.hospital.registration.auth.infrastructure.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * JWT 工具类测试。
 */
class JwtUtilTest {

    @Test
    @DisplayName("JWT 包含 jti、nonce 且有效期为 7200 秒")
    void generate_containsJtiNonceAndTwoHourExpiry() {
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(
                jwtUtil, "secret", "0123456789abcdef0123456789abcdef");
        ReflectionTestUtils.setField(jwtUtil, "expireSeconds", 7200L);

        String token = jwtUtil.generate(4L, "patient_zhang", List.of("PATIENT"));
        Claims claims = jwtUtil.parse(token);

        assertNotNull(claims);
        assertNotNull(claims.getId());
        assertNotNull(claims.get("nonce", String.class));
        assertEquals(7200L,
                (claims.getExpiration().getTime() - claims.getIssuedAt().getTime()) / 1000L);
    }
}
