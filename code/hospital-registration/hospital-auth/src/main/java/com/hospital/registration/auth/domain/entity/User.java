package com.hospital.registration.auth.domain.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户实体。
 */
@Data
public class User {

    private Long id;

    /** 登录账号 */
    private String username;

    /** 密码（BCrypt 哈希） */
    private String password;

    /** 真实姓名 */
    private String realName;

    /** 手机号（脱敏存储） */
    private String phone;

    /** 手机号不可逆索引 */
    private String phoneHash;

    /** 身份证号（脱敏存储） */
    private String idCard;

    /** 身份证号不可逆索引 */
    private String idCardHash;

    /** 用户类型（0患者/1医生/2管理员） */
    private Integer userType;

    /** 账号状态（0禁用/1正常） */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
