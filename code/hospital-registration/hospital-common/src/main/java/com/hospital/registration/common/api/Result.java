package com.hospital.registration.common.api;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一返回结果封装。
 * <p>所有 Controller 接口统一返回 Result&lt;T&gt;，由 GlobalExceptionHandler 兜底异常转译。</p>
 *
 * @param <T> 数据类型
 */
@Data
public class Result<T> implements Serializable {

    /** 业务状态码：0 表示成功，非 0 表示失败 */
    private int code;

    /** 提示信息 */
    private String message;

    /** 业务数据 */
    private T data;

    private Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static <T> Result<T> success() {
        return new Result<>(0, "success", null);
    }

    public static <T> Result<T> success(T data) {
        return new Result<>(0, "success", data);
    }

    public static <T> Result<T> success(String message, T data) {
        return new Result<>(0, message, data);
    }

    public static <T> Result<T> failure(int code, String message) {
        return new Result<>(code, message, null);
    }

    public static <T> Result<T> failure(String message) {
        return new Result<>(500, message, null);
    }
}
