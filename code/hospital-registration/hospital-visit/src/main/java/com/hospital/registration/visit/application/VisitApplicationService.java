package com.hospital.registration.visit.application;

import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.visit.domain.entity.VisitRecord;
import com.hospital.registration.visit.domain.repository.VisitRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 就诊记录应用服务：就诊登记、记录查询。
 * <p>行级隔离由 auth 模块的数据权限插件自动追加过滤条件。</p>
 */
@Service
@RequiredArgsConstructor
public class VisitApplicationService {

    private final VisitRecordRepository visitRecordRepository;

    /**
     * 就诊结果登记（医生）。
     */
    @Transactional
    public void record(Long registrationId, Long patientId, Long doctorId,
                       String diagnosis, String prescription) {
        // 一个挂号单只能产生一条就诊记录
        long exist = visitRecordRepository.countByRegistrationId(registrationId);
        if (exist > 0) {
            throw BizException.of(409, "该挂号单已有就诊记录");
        }
        VisitRecord record = new VisitRecord();
        record.setRegistrationId(registrationId);
        record.setPatientId(patientId);
        record.setDoctorId(doctorId);
        record.setDiagnosis(diagnosis);
        record.setPrescription(prescription);
        record.setVisitTime(LocalDateTime.now());
        visitRecordRepository.save(record);
    }

    /**
     * 分页查询就诊记录（行级隔离自动生效）。
     */
    public PageResult<VisitRecord> page(long pageNum, long pageSize, Long patientId, Long doctorId) {
        return visitRecordRepository.page(pageNum, pageSize, patientId, doctorId);
    }
}
