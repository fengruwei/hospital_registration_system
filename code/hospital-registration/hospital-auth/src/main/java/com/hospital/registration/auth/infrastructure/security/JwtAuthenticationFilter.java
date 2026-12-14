package com.hospital.registration.auth.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.registration.auth.domain.repository.RolePermissionRepository;
import com.hospital.registration.auth.infrastructure.mapper.DoctorIdMapper;
import com.hospital.registration.common.api.Result;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * JWT 认证过滤器：从请求头解析 Token，将登录用户放入 UserContext。
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";
    private static final String REQUEST_NONCE_HEADER = "X-Request-Nonce";
    private static final Pattern NONCE_PATTERN = Pattern.compile("[A-Za-z0-9._-]{16,64}");

    private final JwtUtil jwtUtil;
    private final RolePermissionRepository rolePermissionRepository;
    private final DoctorIdMapper doctorIdMapper;
    private final JwtReplayGuard jwtReplayGuard;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String token = resolveToken(request);
        if (StringUtils.hasText(token)) {
            Claims claims = jwtUtil.parse(token);
            if (claims != null) {
                String jti = claims.getId();
                String tokenNonce = claims.get("nonce", String.class);
                Long userId = claims.get("userId", Long.class);
                String username = claims.getSubject();
                @SuppressWarnings("unchecked")
                List<String> roles = claims.get("roles", List.class);
                if (!StringUtils.hasText(jti)
                        || !StringUtils.hasText(tokenNonce)
                        || userId == null
                        || !StringUtils.hasText(username)) {
                    filterChain.doFilter(request, response);
                    return;
                }
                if (requiresReplayProtection(request)
                        && !acceptRequestNonce(request, response, jti, tokenNonce)) {
                    return;
                }
                List<String> perms = rolePermissionRepository.findPermCodesByUserId(userId);

                LoginUser loginUser = new LoginUser();
                loginUser.setUserId(userId);
                loginUser.setUsername(username);
                loginUser.setRoles(roles);
                loginUser.setPermissions(perms);
                // 医生角色填充 doctorId（供行级数据权限按 doctor_id 过滤）
                if (roles != null && roles.contains("DOCTOR")) {
                    loginUser.setDoctorId(doctorIdMapper.selectDoctorIdByUserId(userId));
                }
                UserContext.set(loginUser);
                setSecurityContext(userId, username, roles, perms);
            }
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            UserContext.clear();
        }
    }

    private String resolveToken(HttpServletRequest request) {
        String bearer = request.getHeader(HEADER);
        if (StringUtils.hasText(bearer) && bearer.startsWith(PREFIX)) {
            return bearer.substring(PREFIX.length());
        }
        return null;
    }

    private boolean requiresReplayProtection(HttpServletRequest request) {
        String method = request.getMethod();
        return "POST".equalsIgnoreCase(method)
                || "PUT".equalsIgnoreCase(method)
                || "PATCH".equalsIgnoreCase(method)
                || "DELETE".equalsIgnoreCase(method);
    }

    private boolean acceptRequestNonce(HttpServletRequest request,
                                       HttpServletResponse response,
                                       String jti,
                                       String tokenNonce) throws IOException {
        String requestNonce = request.getHeader(REQUEST_NONCE_HEADER);
        if (!StringUtils.hasText(requestNonce)
                || !NONCE_PATTERN.matcher(requestNonce).matches()) {
            writeSecurityError(response, 400, "缺少或非法的请求 nonce");
            return false;
        }
        if (!jwtReplayGuard.accept(jti, tokenNonce, requestNonce)) {
            writeSecurityError(response, 409, "重复请求，请刷新后重试");
            return false;
        }
        return true;
    }

    private void writeSecurityError(HttpServletResponse response,
                                    int code,
                                    String message) throws IOException {
        response.setStatus(code);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), Result.failure(code, message));
    }

    /**
     * 将 JWT 角色与权限写入 Spring Security 上下文，
     * 供 /api/admin/** 等路径级权限规则使用。
     */
    private void setSecurityContext(Long userId, String username,
                                    List<String> roles, List<String> permissions) {
        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        if (roles != null) {
            roles.forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role)));
        }
        if (permissions != null) {
            permissions.forEach(permission -> authorities.add(new SimpleGrantedAuthority(permission)));
        }
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userId, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
