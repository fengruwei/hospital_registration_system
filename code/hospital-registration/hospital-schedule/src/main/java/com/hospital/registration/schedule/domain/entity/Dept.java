package com.hospital.registration.schedule.domain.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 科室实体。
 */
@Data
public class Dept {

    private Long id;

    /** 科室名称 */
    private String deptName;

    /** 科室编码 */
    private String deptCode;

    /** 科室简介 */
    private String description;

    /** 状态（0停用/1启用） */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
