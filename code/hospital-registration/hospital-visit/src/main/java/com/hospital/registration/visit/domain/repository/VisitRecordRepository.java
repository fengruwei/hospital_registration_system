package com.hospital.registration.visit.domain.repository;

import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.visit.domain.entity.VisitRecord;

/**
 * 就诊记录仓储。
 */
public interface VisitRecordRepository {

    long countByRegistrationId(Long registrationId);

    void save(VisitRecord record);

    PageResult<VisitRecord> page(long pageNum, long pageSize,
                                 Long patientId, Long doctorId);
}
