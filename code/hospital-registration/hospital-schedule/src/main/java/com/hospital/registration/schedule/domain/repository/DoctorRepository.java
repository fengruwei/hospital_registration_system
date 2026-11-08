package com.hospital.registration.schedule.domain.repository;

import com.hospital.registration.schedule.domain.entity.Doctor;
import com.hospital.registration.schedule.domain.model.DoctorAdminView;

import java.util.List;

/**
 * 医生仓储接口。
 */
public interface DoctorRepository {

    List<DoctorAdminView> listAdmin(Long deptId, String keyword);

    List<DoctorAdminView> listAllAdmin();

    Doctor findById(Long id);

    void save(Doctor doctor);
}
