package com.hospital.registration.auth.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.DataPermissionInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.hospital.registration.auth.infrastructure.security.RowLevelPermissionHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置：分页插件 + 行级数据权限插件 + 乐观锁插件。
 * <p>行级数据权限插件是 C1 复杂度（RBAC + 行级隔离）的落地实现。</p>
 */
@Configuration
@RequiredArgsConstructor
public class MybatisPlusConfig {

    private final RowLevelPermissionHandler rowLevelPermissionHandler;

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 行级数据权限（需放在分页之前，保证 count 与列表一致）
        DataPermissionInterceptor dataPermission = new DataPermissionInterceptor();
        dataPermission.setDataPermissionHandler(rowLevelPermissionHandler);
        interceptor.addInnerInterceptor(dataPermission);
        // 乐观锁插件（挂号单 @Version 字段，保证支付回调与定时关单并发安全）
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        // 分页插件
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
