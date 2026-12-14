package com.hospital.registration.auth.domain.repository;

import java.time.Duration;

/**
 * 密码重置验证码发送端口。
 */
public interface PasswordResetCodeSender {

    /**
     * 发送密码重置验证码。
     *
     * @param username 账号
     * @param maskedPhone 脱敏手机号
     * @param code 一次性验证码
     * @param ttl 有效期
     */
    void send(String username, String maskedPhone, String code, Duration ttl);
}
