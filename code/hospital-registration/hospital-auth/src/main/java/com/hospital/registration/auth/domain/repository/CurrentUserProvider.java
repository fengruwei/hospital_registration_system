package com.hospital.registration.auth.domain.repository;

/**
 * 当前登录用户提供者接口。
 */
public interface CurrentUserProvider {

    Long currentUserId();
}
