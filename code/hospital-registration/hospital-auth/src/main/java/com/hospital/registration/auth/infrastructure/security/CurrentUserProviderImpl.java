package com.hospital.registration.auth.infrastructure.security;

import com.hospital.registration.auth.domain.model.CurrentUser;
import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import org.springframework.stereotype.Component;

/**
 * 当前登录用户提供者实现。
 */
@Component
public class CurrentUserProviderImpl implements CurrentUserProvider {

    @Override
    public CurrentUser currentUser() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            return null;
        }
        return new CurrentUser(loginUser.getUserId(), loginUser.getRoles(), loginUser.getDoctorId());
    }
}
