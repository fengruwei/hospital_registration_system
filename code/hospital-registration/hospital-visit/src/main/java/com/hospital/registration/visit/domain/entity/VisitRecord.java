package com.hospital.registration.visit.domain.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 就诊记录实体。
 */
@Data
public class VisitRecord {

    private Long id;

    /** 关联挂号单 */
    private Long registrationId;

    /** 就诊患者（冗余） */
    private Long patientId;

    /** 接诊医生 */
    private Long doctorId;

    /** 诊断结果 */
    private String diagnosis;

    /** 处方/医嘱 */
    private String prescription;

    /** 就诊时间 */
    private LocalDateTime visitTime;

    private LocalDateTime createTime;
}
