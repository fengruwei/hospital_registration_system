package com.hospital.registration.schedule.application;

import com.hospital.registration.auth.application.DoctorAccountApplicationService;
import com.hospital.registration.auth.application.dto.DoctorAccountCommand;
import com.hospital.registration.auth.application.dto.DoctorAccountUpdateCommand;
import com.hospital.registration.common.enums.EnableStatus;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.application.dto.DoctorCreateCommand;
import com.hospital.registration.schedule.application.dto.DoctorUpdateCommand;
import com.hospital.registration.schedule.domain.entity.Dept;
import com.hospital.registration.schedule.domain.entity.Doctor;
import com.hospital.registration.schedule.domain.model.DoctorAdminView;
import com.hospital.registration.schedule.domain.repository.DeptRepository;
import com.hospital.registration.schedule.domain.repository.DoctorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 医生管理应用服务。
 */
@Service
@RequiredArgsConstructor
public class DoctorAdminApplicationService {

    private final DoctorRepository doctorRepository;
    private final DeptRepository deptRepository;
    private final DoctorAccountApplicationService doctorAccountApplicationService;

    /**
     * 查询医生列表，包含停用医生。
     */
    public List<DoctorAdminView> list(Long deptId, String keyword) {
        return doctorRepository.listAdmin(deptId,
                StringUtils.hasText(keyword) ? keyword.trim() : null);
    }

    /**
     * 新增医生：登录账号与医生档案在同一事务内创建。
     */
    @Transactional
    public Long create(DoctorCreateCommand command) {
        requireDept(command.getDeptId(), true);
        if (doctorAccountApplicationService.usernameExists(command.getUsername())) {
            throw BizException.of(409, "登录账号已存在");
        }

        DoctorAccountCommand accountCommand = new DoctorAccountCommand();
        accountCommand.setUsername(command.getUsername().trim());
        accountCommand.setPassword(command.getPassword());
        accountCommand.setRealName(command.getRealName().trim());
        accountCommand.setPhone(normalize(command.getPhone()));
        Long userId = doctorAccountApplicationService.createDoctorAccount(accountCommand);

        Doctor doctor = new Doctor();
        doctor.setUserId(userId);
        doctor.setDeptId(command.getDeptId());
        doctor.setTitle(normalizeText(command.getTitle()));
        doctor.setSpecialty(normalizeText(command.getSpecialty()));
        doctor.setIntroduction(normalizeText(command.getIntroduction()));
        doctor.setStatus(EnableStatus.ENABLED.getCode());
        doctorRepository.save(doctor);
        return doctor.getId();
    }

    /**
     * 修改医生：同步维护登录账号状态与医生档案。
     */
    @Transactional
    public void update(Long id, DoctorUpdateCommand command) {
        Doctor doctor = requireDoctor(id);
        requireDept(command.getDeptId(), command.getStatus() == EnableStatus.ENABLED.getCode());

        DoctorAccountUpdateCommand accountCommand = new DoctorAccountUpdateCommand();
        accountCommand.setRealName(command.getRealName().trim());
        accountCommand.setPhone(normalize(command.getPhone()));
        accountCommand.setPassword(command.getPassword());
        accountCommand.setStatus(command.getStatus());
        doctorAccountApplicationService.updateDoctorAccount(doctor.getUserId(), accountCommand);

        doctor.setDeptId(command.getDeptId());
        doctor.setTitle(normalizeText(command.getTitle()));
        doctor.setSpecialty(normalizeText(command.getSpecialty()));
        doctor.setIntroduction(normalizeText(command.getIntroduction()));
        doctor.setStatus(command.getStatus());
        doctorRepository.save(doctor);
    }

    /**
     * 停用医生（逻辑删除），同时禁用登录账号。
     */
    @Transactional
    public void disable(Long id) {
        Doctor doctor = requireDoctor(id);
        doctorAccountApplicationService.disableDoctorAccount(doctor.getUserId());
        doctor.setStatus(EnableStatus.DISABLED.getCode());
        doctorRepository.save(doctor);
    }

    private Doctor requireDoctor(Long id) {
        Doctor doctor = doctorRepository.findById(id);
        if (doctor == null) {
            throw BizException.of(404, "医生不存在");
        }
        return doctor;
    }

    private Dept requireDept(Long deptId, boolean requireEnabled) {
        Dept dept = deptRepository.findById(deptId);
        if (dept == null) {
            throw BizException.of(404, "科室不存在");
        }
        if (requireEnabled
                && (dept.getStatus() == null || dept.getStatus() != EnableStatus.ENABLED.getCode())) {
            throw BizException.of(409, "科室已停用，不能分配医生");
        }
        return dept;
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String normalizeText(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }
}
