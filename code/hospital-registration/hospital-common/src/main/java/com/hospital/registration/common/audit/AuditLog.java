package com.hospital.registration.common.audit;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记需要写入操作审计日志的接口方法。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuditLog {

    /**
     * 业务模块名称。
     *
     * @return 模块名称
     */
    String module();

    /**
     * 操作名称。
     *
     * @return 操作名称
     */
    String action();
}
