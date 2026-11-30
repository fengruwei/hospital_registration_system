package com.hospital.registration.schedule.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.domain.entity.Dept;
import com.hospital.registration.schedule.domain.entity.Doctor;
import com.hospital.registration.schedule.domain.repository.DeptRepository;
import com.hospital.registration.schedule.infrastructure.mapper.DeptMapper;
import com.hospital.registration.schedule.infrastructure.mapper.DoctorMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 科室仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class DeptRepositoryImpl implements DeptRepository {

    private final DeptMapper deptMapper;
    private final DoctorMapper doctorMapper;

    @Override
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

    @Override
    public List<Dept> listEnabled() {
        return deptMapper.selectList(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getStatus, 1)
                .orderByAsc(Dept::getId));
    }

    @Override
    public Dept findById(Long id) {
        return deptMapper.selectById(id);
    }

    @Override
    public void save(Dept dept) {
        if (dept.getId() == null) {
            deptMapper.insert(dept);
        } else {
            if (deptMapper.updateById(dept) != 1) {
                throw BizException.of(409, "科室信息已变更，请重试");
            }
        }
    }

    @Override
    public boolean existsName(String deptName, Long excludeId) {
        Long count = deptMapper.selectCount(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getDeptName, deptName)
                .ne(excludeId != null, Dept::getId, excludeId));
        return count != null && count > 0;
    }

    @Override
    public boolean existsCode(String deptCode, Long excludeId) {
        Long count = deptMapper.selectCount(new LambdaQueryWrapper<Dept>()
                .eq(Dept::getDeptCode, deptCode)
                .ne(excludeId != null, Dept::getId, excludeId));
        return count != null && count > 0;
    }

    @Override
    public long countDoctorsByDeptAndStatus(Long deptId, int status) {
        Long count = doctorMapper.selectCount(new LambdaQueryWrapper<Doctor>()
                .eq(Doctor::getDeptId, deptId)
                .eq(Doctor::getStatus, status));
        return count == null ? 0 : count;
    }
}
