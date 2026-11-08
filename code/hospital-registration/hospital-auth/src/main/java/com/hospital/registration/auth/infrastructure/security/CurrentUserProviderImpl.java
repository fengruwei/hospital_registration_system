package com.hospital.registration.auth.infrastructure.security;

import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import org.springframework.stereotype.Component;

/**
 * 当前登录用户提供者实现。
 */
@Component
public class CurrentUserProviderImpl implements CurrentUserProvider {

    @Override
    public Long currentUserId() {
        return UserContext.getUserId();
    }
}
