package com.hospital.registration.auth.domain.repository;

import java.time.Duration;
import java.util.Optional;

/**
 * 密码重置验证码仓储。
 */
public interface PasswordResetCodeRepository {

    /**
     * 保存验证码。
     *
     * @param username 账号
     * @param code 验证码
     * @param ttl 有效期
     */
    void save(String username, String code, Duration ttl);

    /**
     * 原子读取并删除验证码。
     *
     * @param username 账号
     * @return 验证码
     */
    Optional<String> consume(String username);
}
