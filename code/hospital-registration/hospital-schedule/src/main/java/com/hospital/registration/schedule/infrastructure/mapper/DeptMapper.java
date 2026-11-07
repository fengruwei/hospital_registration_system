package com.hospital.registration.schedule.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.schedule.domain.entity.Dept;
import org.apache.ibatis.annotations.Mapper;

/**
 * 科室 Mapper（基础设施层）。
 */
@Mapper
public interface DeptMapper extends BaseMapper<Dept> {
}
