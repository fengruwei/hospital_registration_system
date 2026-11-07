package com.hospital.registration.visit.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 就诊记录实体。
 */
@Data
@TableName("t_visit_record")
public class VisitRecord {

    @TableId(type = IdType.AUTO)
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
