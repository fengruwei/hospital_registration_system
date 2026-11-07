package com.hospital.registration.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * SpringDoc OpenAPI 配置（接口文档，覆盖 ≥80% 接口）。
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("医院挂号管理系统 API")
                .description("医院挂号管理系统接口文档（单体分层架构）")
                .version("1.0.0"));
    }
}
