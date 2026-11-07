package com.hospital.registration.schedule.domain.model;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理员医生列表视图。
 */
@Data
public class DoctorAdminView {

    private Long id;

    private Long userId;

    private String username;

    private String realName;

    private String phone;

    private Long deptId;

    private String deptName;

    private String title;

    private String specialty;

    private String introduction;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
