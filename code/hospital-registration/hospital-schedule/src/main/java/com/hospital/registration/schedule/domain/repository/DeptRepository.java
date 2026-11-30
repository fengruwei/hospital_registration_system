package com.hospital.registration.schedule.domain.repository;

import com.hospital.registration.schedule.domain.entity.Dept;

import java.util.List;

/**
 * 科室仓储接口。
 */
public interface DeptRepository {

    List<Dept> list(String keyword);

    /** 查询启用科室。 */
    List<Dept> listEnabled();

    Dept findById(Long id);

    void save(Dept dept);

    boolean existsName(String deptName, Long excludeId);

    boolean existsCode(String deptCode, Long excludeId);

    long countDoctorsByDeptAndStatus(Long deptId, int status);
}
