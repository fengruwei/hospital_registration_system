package com.hospital.registration.auth.domain.model;

import com.hospital.registration.common.exception.BizException;

import java.math.BigDecimal;

/**
 * 系统参数值类型。
 */
public enum ConfigValueType {

    STRING,
    INTEGER,
    DECIMAL,
    BOOLEAN;

    /**
     * 将数据库中的类型编码转换为枚举。
     *
     * @param code 类型编码
     * @return 参数值类型
     */
    public static ConfigValueType fromCode(String code) {
        if (code == null) {
            throw BizException.of(500, "系统参数类型不能为空");
        }
        try {
            return valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw BizException.of(500, "不支持的系统参数类型: " + code);
        }
    }

    /**
     * 校验参数值是否符合当前类型。
     *
     * @param value 参数值
     */
    public void validate(String value) {
        if (value == null) {
            throw BizException.of(400, "系统参数值不能为空");
        }
        try {
            switch (this) {
                case INTEGER -> Integer.parseInt(value.trim());
                case DECIMAL -> new BigDecimal(value.trim());
                case BOOLEAN -> {
                    if (!"true".equalsIgnoreCase(value.trim())
                            && !"false".equalsIgnoreCase(value.trim())) {
                        throw BizException.of(400, "布尔参数只能填写 true 或 false");
                    }
                }
                case STRING -> {
                    // 字符串参数无需额外格式校验。
                }
            }
        } catch (NumberFormatException ex) {
            throw BizException.of(400, "系统参数值与类型不匹配");
        }
    }
}
