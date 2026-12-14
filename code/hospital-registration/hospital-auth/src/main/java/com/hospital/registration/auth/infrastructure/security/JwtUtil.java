package com.hospital.registration.auth.infrastructure.security;

import com.hospital.registration.auth.domain.repository.TokenIssuer;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * JWT 工具类：生成与解析 Token。
 * <p>密钥由环境变量 JWT_SECRET 注入，禁止硬编码。</p>
 */
@Component
public class JwtUtil implements TokenIssuer {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expire-seconds:7200}")
    private long expireSeconds;

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 Token。
     *
     * @param userId   用户 ID
     * @param username 用户名
     * @param roles    角色编码列表
     */
    @Override
    public String generate(Long userId, String username, List<String> roles) {
        Date now = new Date();
        return Jwts.builder()
                .setId(UUID.randomUUID().toString().replace("-", ""))
                .setSubject(username)
                .claim("userId", userId)
                .claim("roles", roles)
                .claim("nonce", UUID.randomUUID().toString().replace("-", ""))
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + expireSeconds * 1000))
                .signWith(key(), SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 解析 Token，返回 Claims；无效或过期返回 null。
     */
    public Claims parse(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(key())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (Exception e) {
            return null;
        }
    }
}
