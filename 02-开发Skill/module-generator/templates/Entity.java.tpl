package com.hospital.{{module}}.domain;

import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * {{Entity}} 领域实体。
 * 纯业务规则，不依赖任何框架注解。
 *
 * @author 架构设计说明书 3.3 节分层约束
 */
@Getter
public class {{Entity}} {

    private Long id;
    private String field;
    private BigDecimal amount;
    private LocalDateTime createTime;

    /**
     * 创建 {{Entity}}，业务校验规则在此收敛。
     */
    public static {{Entity}} create(String field) {
        if (field == null || field.isBlank()) {
            throw new IllegalArgumentException("field 不能为空");
        }
        {{Entity}} entity = new {{Entity}}();
        entity.field = field;
        entity.createTime = LocalDateTime.now();
        return entity;
    }
}
