package com.hospital.registration.schedule.domain.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 医生档案实体。
 */
@Data
public class Doctor {

    private Long id;

    /** 关联登录账号 */
    private Long userId;

    /** 所属科室 */
    private Long deptId;

    /** 职称 */
    private String title;

    /** 擅长领域 */
    private String specialty;

    /** 医生简介 */
    private String introduction;

    /** 状态（0停诊/1在岗） */
    private Integer status;

    /** 医生姓名（联查 t_user.real_name，非表字段） */
    private String realName;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
