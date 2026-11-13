package com.hospital.registration.app.application.dto;

import lombok.Data;

import java.util.List;

/**
 * 当前用户个人信息视图。
 */
@Data
public class ProfileView {

    private Long userId;
    private String username;
    private String realName;
    private String maskedPhone;
    private String maskedIdCard;
    private List<String> roles;
    private DoctorProfileView doctor;
}
