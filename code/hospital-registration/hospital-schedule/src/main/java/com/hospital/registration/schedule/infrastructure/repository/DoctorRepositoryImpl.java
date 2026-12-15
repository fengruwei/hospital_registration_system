package com.hospital.registration.schedule.infrastructure.repository;

import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.domain.entity.Doctor;
import com.hospital.registration.schedule.domain.model.DoctorAdminView;
import com.hospital.registration.schedule.domain.repository.DoctorRepository;
import com.hospital.registration.schedule.infrastructure.mapper.DoctorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 医生仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class DoctorRepositoryImpl implements DoctorRepository {

    private final DoctorMapper doctorMapper;

    @Override
    public List<DoctorAdminView> listAdmin(Long deptId, String keyword) {
        return doctorMapper.selectAdminList(deptId, keyword);
    }

    @Override
    public List<DoctorAdminView> listAllAdmin() {
        return doctorMapper.selectAdminList(null, null);
    }

    @Override
    public List<Doctor> listEnabledByDept(Long deptId) {
        return doctorMapper.selectWithRealName(deptId);
    }

    @Override
    public Doctor findById(Long id) {
        return doctorMapper.selectDoctorById(id);
    }

    @Override
    public Doctor findByUserId(Long userId) {
        return doctorMapper.selectByUserId(userId);
    }

    @Override
    public void save(Doctor doctor) {
        if (doctor.getId() == null) {
            doctorMapper.insert(doctor);
        } else {
            if (doctorMapper.updateById(doctor) != 1) {
                throw BizException.of(409, "医生信息已变更，请重试");
            }
        }
    }
}
