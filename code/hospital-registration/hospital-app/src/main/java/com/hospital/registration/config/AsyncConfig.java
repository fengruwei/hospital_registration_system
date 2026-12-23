package com.hospital.registration.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.core.task.TaskDecorator;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.slf4j.MDC;

import java.util.Map;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步事件处理线程池配置。
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    /**
     * 透传请求上下文中的 traceId/spanId 到异步线程。
     *
     * @return MDC 上下文装饰器
     */
    @Bean
    public TaskDecorator mdcTaskDecorator() {
        return runnable -> {
            Map<String, String> submittedContext = MDC.getCopyOfContextMap();
            return () -> {
                Map<String, String> previousContext = MDC.getCopyOfContextMap();
                applyMdcContext(submittedContext);
                try {
                    runnable.run();
                } finally {
                    applyMdcContext(previousContext);
                }
            };
        };
    }

    /**
     * 消息事件专用线程池，队列满时回退到调用线程执行以避免丢事件。
     *
     * @return 消息事件执行器
     */
    @Bean(name = "messageEventExecutor")
    @Primary
    public TaskExecutor messageEventExecutor(TaskDecorator mdcTaskDecorator) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("message-event-");
        executor.setTaskDecorator(mdcTaskDecorator);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }

    private void applyMdcContext(Map<String, String> context) {
        if (context == null || context.isEmpty()) {
            MDC.clear();
        } else {
            MDC.setContextMap(context);
        }
    }
}
