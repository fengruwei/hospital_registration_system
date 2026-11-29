package com.hospital.registration.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.registration.auth.application.OperationLogApplicationService;
import com.hospital.registration.auth.domain.model.OperationLog;
import com.hospital.registration.auth.infrastructure.security.LoginUser;
import com.hospital.registration.auth.infrastructure.security.UserContext;
import com.hospital.registration.common.audit.AuditLog;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 操作审计日志切面。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class OperationLogAspect {

    private static final int MAX_PARAMS_LENGTH = 2000;
    private static final int MAX_ERROR_LENGTH = 1000;

    private static final Pattern SENSITIVE_JSON_PATTERN = Pattern.compile(
            "(\"(?:password|oldPassword|newPassword|confirmPassword|phone|idCard|diagnosis|prescription)\"\\s*:\\s*)\"[^\"]*\"",
            Pattern.CASE_INSENSITIVE);

    private final OperationLogApplicationService operationLogApplicationService;
    private final ObjectMapper objectMapper;

    /**
     * 记录标注了 {@link AuditLog} 的接口调用结果。
     *
     * @param joinPoint 切点
     * @param auditLog 审计注解
     * @return 原方法返回值
     * @throws Throwable 原方法异常
     */
    @Around("@annotation(auditLog)")
    public Object around(ProceedingJoinPoint joinPoint, AuditLog auditLog) throws Throwable {
        long startedAt = System.nanoTime();
        Throwable failure = null;
        try {
            return joinPoint.proceed();
        } catch (Throwable ex) {
            failure = ex;
            throw ex;
        } finally {
            long durationMs = (System.nanoTime() - startedAt) / 1_000_000L;
            recordSafely(joinPoint.getArgs(), auditLog, failure, durationMs);
        }
    }

    private void recordSafely(Object[] args, AuditLog auditLog,
                              Throwable failure, long durationMs) {
        try {
            LoginUser loginUser = UserContext.get();
            HttpServletRequest request = currentRequest();
            OperationLog operationLog = new OperationLog();
            if (loginUser != null) {
                operationLog.setOperatorId(loginUser.getUserId());
                operationLog.setOperatorName(loginUser.getUsername());
                List<String> roles = loginUser.getRoles();
                operationLog.setRoleCodes(roles == null ? null : String.join(",", roles));
            }
            operationLog.setModule(auditLog.module());
            operationLog.setAction(auditLog.action());
            if (request != null) {
                operationLog.setHttpMethod(request.getMethod());
                operationLog.setRequestUri(request.getRequestURI());
                operationLog.setIp(resolveIp(request));
            }
            operationLog.setRequestParams(serializeAndMask(args));
            operationLog.setSuccess(failure == null);
            operationLog.setErrorMessage(failure == null
                    ? null : truncate(failure.getMessage(), MAX_ERROR_LENGTH));
            operationLog.setDurationMs(durationMs);
            operationLog.setCreateTime(LocalDateTime.now());
            operationLogApplicationService.record(operationLog);
        } catch (Exception ex) {
            log.error("写入操作日志失败: {}", ex.getMessage());
        }
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
            return attributes.getRequest();
        }
        return null;
    }

    private String serializeAndMask(Object[] args) {
        String raw;
        try {
            raw = objectMapper.writeValueAsString(args);
        } catch (JsonProcessingException ex) {
            raw = Arrays.toString(Arrays.stream(args)
                    .map(arg -> arg == null ? "null" : arg.getClass().getSimpleName())
                    .toArray());
        }
        String masked = SENSITIVE_JSON_PATTERN.matcher(raw).replaceAll("$1\"***\"");
        return truncate(masked, MAX_PARAMS_LENGTH);
    }

    private String resolveIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
