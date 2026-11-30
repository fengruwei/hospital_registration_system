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

    /** 查询指定科室的启用医生。 */
    List<Doctor> listEnabledByDept(Long deptId);

    Doctor findById(Long id);

    /**
     * 按登录用户 ID 查询医生档案。
     *
     * @param userId 登录用户 ID
     * @return 医生档案
     */
    Doctor findByUserId(Long userId);

    void save(Doctor doctor);
}
