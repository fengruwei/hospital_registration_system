package com.hospital.registration.visit.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.hospital.registration.visit.domain.entity.VisitRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 就诊记录 Mapper（基础设施层）。
 */
@Mapper
public interface VisitRecordMapper extends BaseMapper<VisitRecord> {
}
