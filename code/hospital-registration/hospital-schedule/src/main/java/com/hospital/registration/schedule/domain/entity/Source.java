package com.hospital.registration.schedule.domain.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 号源实体。
 */
@Data
public class Source {

    private Long id;

    /** 所属排班 */
    private Long scheduleId;

    /** 号源序号（防超约兜底键） */
    private Integer sourceNo;

    /** 状态（0可用/1锁定/2占用） */
    private Integer status;

    private LocalDateTime createTime;
}
