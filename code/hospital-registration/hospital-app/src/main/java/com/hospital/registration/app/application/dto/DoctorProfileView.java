package com.hospital.registration.app.application.dto;

import lombok.Data;

/**
 * 医生可维护的个人档案视图。
 */
@Data
public class DoctorProfileView {

    private Long doctorId;
    private Long deptId;
    private String deptName;
    private String title;
    private String specialty;
    private String introduction;
}
