package com.hospital.registration.auth.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.registration.auth.infrastructure.security.JwtAuthenticationFilter;
import com.hospital.registration.common.api.Result;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * 安全配置：关闭 Session，使用 JWT 无状态认证。
 * <p>放行登录/注册/Swagger 接口，其余接口由 JWT 过滤器鉴权。</p>
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login", "/api/auth/register",
                                "/api/auth/password-reset/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers("/actuator/prometheus").permitAll()
                        .requestMatchers("/actuator/**").hasRole("ADMIN")
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/admin/roles", "/api/admin/roles/**",
                                "/api/admin/permissions", "/api/admin/users", "/api/admin/users/**")
                        .access(roleAndPermission("ADMIN", "user:manage"))
                        .requestMatchers("/api/admin/system-configs", "/api/admin/system-configs/**")
                        .access(roleAndPermission("ADMIN", "config:manage"))
                        .requestMatchers("/api/admin/operation-logs", "/api/admin/operation-logs/**")
                        .access(roleAndPermission("ADMIN", "audit:view"))
                        .requestMatchers("/api/admin/messages", "/api/admin/messages/**")
                        .access(roleAndPermission("ADMIN", "message:manage"))
                        .requestMatchers("/api/admin/depts", "/api/admin/depts/**",
                                "/api/admin/doctors", "/api/admin/doctors/**",
                                "/api/admin/schedules", "/api/admin/schedules/**")
                        .access(roleAndPermission("ADMIN", "schedule:manage"))
                        .requestMatchers("/api/admin/**")
                        .access(roleAndPermission("ADMIN", "user:manage"))
                        .requestMatchers("/api/statistics/**")
                        .access(roleAndPermission("ADMIN", "stat:view"))
                        .requestMatchers(HttpMethod.POST, "/api/payment/callback")
                        .access(roleAndPermission("ADMIN", "payment:callback"))
                        .requestMatchers(HttpMethod.POST,
                                "/api/registration/create",
                                "/api/registration/pay")
                        .access(roleAndPermission("PATIENT", "reg:create"))
                        .requestMatchers(HttpMethod.POST, "/api/registration/cancel/**")
                        .access(roleAndPermission("PATIENT", "reg:cancel"))
                        .requestMatchers(HttpMethod.POST, "/api/registration/checkin/**")
                        .access(roleAndPermission("DOCTOR", "visit:record"))
                        .requestMatchers("/api/registration/**").authenticated()
                        .requestMatchers("/api/visit/complete")
                        .access(roleAndPermission("DOCTOR", "visit:record"))
                        .requestMatchers("/api/visit/**").authenticated()
                        .requestMatchers("/api/message/**").hasAuthority("message:view")
                        .requestMatchers("/api/schedule/publish", "/api/schedule/stop/**")
                        .access(roleAndPermission("ADMIN", "schedule:manage"))
                        .requestMatchers("/api/schedule/list",
                                "/api/schedule/*/availability",
                                "/api/schedule/*/sources",
                                "/api/master/**").hasAuthority("source:query")
                        .requestMatchers("/api/profile", "/api/profile/**", "/api/auth/me")
                        .authenticated()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(handler -> handler
                        .authenticationEntryPoint((request, response, exception) ->
                                writeSecurityError(response, HttpStatus.UNAUTHORIZED.value(), "未登录或登录已过期"))
                        .accessDeniedHandler((request, response, exception) ->
                                writeSecurityError(response, HttpStatus.FORBIDDEN.value(), "无权访问该接口"))
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private AuthorizationManager<RequestAuthorizationContext> roleAndPermission(
            String roleCode, String permissionCode) {
        return AuthorizationManagers.allOf(
                AuthorityAuthorizationManager.<RequestAuthorizationContext>hasRole(roleCode),
                AuthorityAuthorizationManager.<RequestAuthorizationContext>hasAuthority(permissionCode));
    }

    private void writeSecurityError(HttpServletResponse response, int code, String message) throws java.io.IOException {
        response.setStatus(code);
        response.setCharacterEncoding("UTF-8");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), Result.failure(code, message));
    }
}
