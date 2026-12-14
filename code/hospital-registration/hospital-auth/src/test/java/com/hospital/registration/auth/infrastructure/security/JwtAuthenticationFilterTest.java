package com.hospital.registration.auth.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.registration.auth.domain.repository.RolePermissionRepository;
import com.hospital.registration.auth.infrastructure.mapper.DoctorIdMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * JWT 认证与防重放过滤器测试。
 */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private RolePermissionRepository rolePermissionRepository;

    @Mock
    private DoctorIdMapper doctorIdMapper;

    @Mock
    private JwtReplayGuard jwtReplayGuard;

    private JwtUtil jwtUtil;
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(
                jwtUtil, "secret", "0123456789abcdef0123456789abcdef");
        ReflectionTestUtils.setField(jwtUtil, "expireSeconds", 7200L);
        filter = new JwtAuthenticationFilter(
                jwtUtil, rolePermissionRepository, doctorIdMapper,
                jwtReplayGuard, new ObjectMapper());
    }

    @Test
    @DisplayName("写请求缺少 X-Request-Nonce 时返回 400")
    void writeRequest_withoutNonceRejected() throws Exception {
        MockHttpServletRequest request = postRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicBoolean invoked = new AtomicBoolean(false);

        filter.doFilter(request, response,
                (servletRequest, servletResponse) -> invoked.set(true));

        assertEquals(400, response.getStatus());
        assertFalse(invoked.get());
    }

    @Test
    @DisplayName("写请求 nonce 首次通过，重复时返回 409")
    void writeRequest_replayedNonceRejected() throws Exception {
        when(jwtReplayGuard.accept(anyString(), anyString(), eq("nonce-1234567890")))
                .thenReturn(true, false);

        MockHttpServletRequest first = postRequest();
        first.addHeader("X-Request-Nonce", "nonce-1234567890");
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        AtomicBoolean firstInvoked = new AtomicBoolean(false);
        filter.doFilter(first, firstResponse,
                (servletRequest, servletResponse) -> firstInvoked.set(true));

        MockHttpServletRequest second = postRequest();
        second.addHeader("X-Request-Nonce", "nonce-1234567890");
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();
        AtomicBoolean secondInvoked = new AtomicBoolean(false);
        filter.doFilter(second, secondResponse,
                (servletRequest, servletResponse) -> secondInvoked.set(true));

        assertTrue(firstInvoked.get());
        assertEquals(200, firstResponse.getStatus());
        assertFalse(secondInvoked.get());
        assertEquals(409, secondResponse.getStatus());
    }

    private MockHttpServletRequest postRequest() {
        MockHttpServletRequest request =
                new MockHttpServletRequest("POST", "/api/registration/create");
        request.addHeader("Authorization", "Bearer "
                + jwtUtil.generate(4L, "patient_zhang", List.of("PATIENT")));
        return request;
    }
}
