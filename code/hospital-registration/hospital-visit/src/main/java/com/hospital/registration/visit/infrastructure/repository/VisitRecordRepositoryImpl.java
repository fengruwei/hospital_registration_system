package com.hospital.registration.visit.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.visit.domain.entity.VisitRecord;
import com.hospital.registration.visit.domain.repository.VisitRecordRepository;
import com.hospital.registration.visit.infrastructure.mapper.VisitRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 就诊记录仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class VisitRecordRepositoryImpl implements VisitRecordRepository {

    private final VisitRecordMapper visitRecordMapper;

    @Override
    public long countByRegistrationId(Long registrationId) {
        Long count = visitRecordMapper.selectCount(new LambdaQueryWrapper<VisitRecord>()
                .eq(VisitRecord::getRegistrationId, registrationId));
        return count == null ? 0 : count;
    }

    @Override
    public void save(VisitRecord record) {
        visitRecordMapper.insert(record);
    }

    @Override
    public PageResult<VisitRecord> page(long pageNum, long pageSize,
                                        Long patientId, Long doctorId) {
        LambdaQueryWrapper<VisitRecord> wrapper = new LambdaQueryWrapper<>();
        if (patientId != null) {
            wrapper.eq(VisitRecord::getPatientId, patientId);
        }
        if (doctorId != null) {
            wrapper.eq(VisitRecord::getDoctorId, doctorId);
        }
        wrapper.orderByDesc(VisitRecord::getCreateTime);
        Page<VisitRecord> page = visitRecordMapper.selectPage(
                new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(
                page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
}
