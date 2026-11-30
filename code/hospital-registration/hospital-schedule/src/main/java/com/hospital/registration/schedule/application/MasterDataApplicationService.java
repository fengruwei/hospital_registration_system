package com.hospital.registration.schedule.application;

import com.hospital.registration.schedule.domain.entity.Dept;
import com.hospital.registration.schedule.domain.entity.Doctor;
import com.hospital.registration.schedule.domain.repository.DeptRepository;
import com.hospital.registration.schedule.domain.repository.DoctorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 患者端基础数据查询服务。
 */
@Service
@RequiredArgsConstructor
public class MasterDataApplicationService {

    private final DeptRepository deptRepository;
    private final DoctorRepository doctorRepository;

    /**
     * 查询启用科室。
     *
     * @return 科室列表
     */
    public List<Dept> listEnabledDepts() {
        return deptRepository.listEnabled();
    }

    /**
     * 查询科室下启用医生。
     *
     * @param deptId 科室 ID
     * @return 医生列表
     */
    public List<Doctor> listEnabledDoctors(Long deptId) {
        return doctorRepository.listEnabledByDept(deptId);
    }
}
