package com.hospital.registration.auth.application.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 登录结果。
 */
@Data
@AllArgsConstructor
public class LoginResult {

    private String token;

    private Long userId;

    private String username;

    private String realName;

    private List<String> roles;
}
