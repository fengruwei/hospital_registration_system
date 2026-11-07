package com.hospital.registration.common.exception;

import lombok.Getter;

/**
 * 业务异常。
 * <p>由 application 层抛出，GlobalExceptionHandler 统一转译为 Result 返回。
 * 禁止在 Controller 层捕获后吞掉异常。</p>
 */
@Getter
public class BizException extends RuntimeException {

    /** 业务状态码 */
    private final int code;

    public BizException(String message) {
        super(message);
        this.code = 500;
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public static BizException of(String message) {
        return new BizException(message);
    }

    public static BizException of(int code, String message) {
        return new BizException(code, message);
    }
}
