package com.hospital.registration.registration.infrastructure.config;

import com.hospital.registration.registration.domain.repository.SourceLockRepository;
import com.hospital.registration.registration.domain.service.RegistrationStateMachine;
import com.hospital.registration.registration.domain.service.SourceLockService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 号源锁领域服务装配。
 */
@Configuration
public class SourceLockConfig {

    /**
     * 创建无框架依赖的号源锁领域服务。
     *
     * @param sourceLockRepository 号源锁仓储
     * @return 号源锁领域服务
     */
    @Bean
    public SourceLockService sourceLockService(SourceLockRepository sourceLockRepository) {
        return new SourceLockService(sourceLockRepository);
    }

    /**
     * 创建无框架依赖的挂号状态机。
     *
     * @return 挂号状态机
     */
    @Bean
    public RegistrationStateMachine registrationStateMachine() {
        return new RegistrationStateMachine();
    }
}
