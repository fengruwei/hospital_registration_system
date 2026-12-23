package com.hospital.registration.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.core.task.TaskDecorator;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AsyncConfigTest {

    @Test
    @DisplayName("MDC 装饰器透传 traceId/spanId 并在任务结束后恢复线程原上下文")
    void mdcTaskDecorator_propagatesAndRestoresContext() {
        TaskDecorator decorator = new AsyncConfig().mdcTaskDecorator();
        MDC.put("traceId", "trace-submit");
        MDC.put("spanId", "span-submit");
        AtomicReference<String> trace = new AtomicReference<>();
        AtomicReference<String> span = new AtomicReference<>();

        Runnable decorated = decorator.decorate(() -> {
            trace.set(MDC.get("traceId"));
            span.set(MDC.get("spanId"));
        });

        MDC.put("traceId", "trace-worker");
        MDC.remove("spanId");
        try {
            decorated.run();

            assertEquals("trace-submit", trace.get());
            assertEquals("span-submit", span.get());
            assertEquals("trace-worker", MDC.get("traceId"));
            assertNull(MDC.get("spanId"));
        } finally {
            MDC.clear();
        }
    }
}
