package com.hospital.registration.schedule.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hospital.registration.common.enums.EnableStatus;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.application.dto.DeptCommand;
import com.hospital.registration.schedule.domain.entity.Dept;
import com.hospital.registration.schedule.domain.entity.Doctor;
import com.hospital.registration.schedule.infrastructure.mapper.DeptMapper;
import com.hospital.registration.schedule.infrastructure.mapper.DoctorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;

/**
 * 科室管理应用服务。
 */
@Service
@RequiredArgsConstructor
public class DeptAdminApplicationService {

    private final DeptMapper deptMapper;
    private final DoctorMapper doctorMapper;

    /**
     * 查询科室列表，包含停用科室。
     */
    public List<Dept> list(String keyword) {
        LambdaQueryWrapper<Dept> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.trim();
            wrapper.and(query -> query
                    .like(Dept::getDeptName, trimmed)
                    .or()
                    .like(Dept::getDeptCode, trimmed));
        }
        wrapper.orderByDesc(Dept::getStatus).orderByAsc(Dept::getId);
        return deptMapper.selectList(wrapper);
    }

    /**
     * 新增科室。
     */
    @Transactional
    public Long create(DeptCommand command) {
        String deptName = command.getDeptName().trim();
        String deptCode = normalizeCode(command.getDeptCode());
        validateUnique(deptName, deptCode, null);

        Dept dept = new Dept();
        dept.setDeptName(deptName);
        dept.setDeptCode(deptCode);
        dept.setDescription(normalizeText(command.getDescription()));
        dept.setStatus(command.getStatus() == null
                ? EnableStatus.ENABLED.getCode() : command.getStatus());
        deptMapper.insert(dept);
        return dept.getId();
    }

    /**
     * 修改科室。
     */
    @Transactional
    public void update(Long id, DeptCommand command) {
        Dept dept = requireDept(id);
        String deptName = command.getDeptName().trim();
        String deptCode = normalizeCode(command.getDeptCode());
        validateUnique(deptName, deptCode, id);

        Integer status = command.getStatus() == null
                ? EnableStatus.ENABLED.getCode() : command.getStatus();
        if (status == EnableStatus.DISABLED.getCode()) {
            rejectWhenActiveDoctorsExist(id);
        }

        dept.setDeptName(deptName);
        dept.setDeptCode(deptCode);
        dept.setDescription(normalizeText(command.getDescription()));
        dept.setStatus(status);
        deptMapper.updateById(dept);
    }

    /**
     * 停用科室（逻辑删除）。
     */
    @Transactional
    public void disable(Long id) {
        Dept dept = requireDept(id);
        rejectWhenActiveDoctorsExist(id);
        dept.setStatus(EnableStatus.DISABLED.getCode());
        deptMapper.updateById(dept);
    }

    private Dept requireDept(Long id) {
        Dept dept = deptMapper.selectById(id);
        if (dept == null) {
            throw BizException.of(404, "科室不存在");
        }
        return dept;
    }

    private void validateUnique(String deptName, String deptCode, Long excludeId) {
        Long nameCount = deptMapper.selectCount(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getDeptName, deptName)
                .ne(excludeId != null, Dept::getId, excludeId));
        if (nameCount != null && nameCount > 0) {
            throw BizException.of(409, "科室名称已存在");
        }

        Long codeCount = deptMapper.selectCount(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getDeptCode, deptCode)
                .ne(excludeId != null, Dept::getId, excludeId));
        if (codeCount != null && codeCount > 0) {
            throw BizException.of(409, "科室编码已存在");
        }
    }

    private void rejectWhenActiveDoctorsExist(Long deptId) {
        Long doctorCount = doctorMapper.selectCount(new LambdaQueryWrapper<Doctor>()
                .eq(Doctor::getDeptId, deptId)
                .eq(Doctor::getStatus, EnableStatus.ENABLED.getCode()));
        if (doctorCount != null && doctorCount > 0) {
            throw BizException.of(409, "该科室下仍有在岗医生，请先停用医生");
        }
    }

    private String normalizeCode(String deptCode) {
        return deptCode.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeText(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }
}
