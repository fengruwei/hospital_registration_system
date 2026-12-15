package com.hospital.registration.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * traceId 过滤器测试。
 */
class TraceIdFilterTest {

    @Test
    @DisplayName("沿用合法 traceId、写入响应头并在请求结束后清理 MDC")
    void traceId_isPropagatedAndCleared() throws Exception {
        TraceIdFilter filter = new TraceIdFilter();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(TraceIdFilter.HEADER, "trace-123");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> observed = new AtomicReference<>();
        AtomicReference<String> observedSpan = new AtomicReference<>();

        filter.doFilter(request, response,
                (servletRequest, servletResponse) -> {
                    observed.set(MDC.get(TraceIdFilter.MDC_KEY));
                    observedSpan.set(MDC.get(TraceIdFilter.SPAN_MDC_KEY));
                });

        assertEquals("trace-123", response.getHeader(TraceIdFilter.HEADER));
        assertEquals("trace-123", observed.get());
        assertEquals(response.getHeader(TraceIdFilter.SPAN_HEADER), observedSpan.get());
        assertEquals(16, observedSpan.get().length());
        assertNull(MDC.get(TraceIdFilter.MDC_KEY));
        assertNull(MDC.get(TraceIdFilter.SPAN_MDC_KEY));
    }
}
