package com.hospital.registration.auth.domain.repository;

import com.hospital.registration.auth.domain.model.CurrentUser;

/**
 * 当前登录用户提供者接口。
 */
public interface CurrentUserProvider {

    /**
     * 获取当前登录用户。
     *
     * @return 当前用户，未登录时返回 null
     */
    CurrentUser currentUser();

    /**
     * 获取当前用户 ID。
     *
     * @return 用户 ID，未登录时返回 null
     */
    default Long currentUserId() {
        CurrentUser user = currentUser();
        return user == null ? null : user.userId();
    }
}
