package com.hospital.registration.auth.domain.repository;

import java.util.List;

/**
 * JWT Token 签发接口。
 */
public interface TokenIssuer {

    /**
     * 生成 Token。
     *
     * @param userId 用户 ID
     * @param username 用户名
     * @param roles 角色编码
     * @return Token
     */
    String generate(Long userId, String username, List<String> roles);
}
