package com.hospital.registration.visit.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.visit.application.dto.RecordVisitCommand;
import com.hospital.registration.visit.domain.entity.VisitRecord;
import com.hospital.registration.visit.infrastructure.mapper.VisitRecordMapper;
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

    private final VisitRecordMapper visitRecordMapper;

    /**
     * 就诊结果登记（医生）。
     */
    @Transactional
    public void record(RecordVisitCommand command) {
        // 一个挂号单只能产生一条就诊记录
        long exist = visitRecordMapper.selectCount(new LambdaQueryWrapper<VisitRecord>()
                .eq(VisitRecord::getRegistrationId, command.getRegistrationId()));
        if (exist > 0) {
            throw BizException.of(409, "该挂号单已有就诊记录");
        }
        VisitRecord record = new VisitRecord();
        record.setRegistrationId(command.getRegistrationId());
        record.setPatientId(command.getPatientId());
        record.setDoctorId(command.getDoctorId());
        record.setDiagnosis(command.getDiagnosis());
        record.setPrescription(command.getPrescription());
        record.setVisitTime(LocalDateTime.now());
        visitRecordMapper.insert(record);
    }

    /**
     * 分页查询就诊记录（行级隔离自动生效）。
     */
    public PageResult<VisitRecord> page(long pageNum, long pageSize, Long patientId, Long doctorId) {
        LambdaQueryWrapper<VisitRecord> wrapper = new LambdaQueryWrapper<>();
        if (patientId != null) {
            wrapper.eq(VisitRecord::getPatientId, patientId);
        }
        if (doctorId != null) {
            wrapper.eq(VisitRecord::getDoctorId, doctorId);
        }
        wrapper.orderByDesc(VisitRecord::getCreateTime);
        Page<VisitRecord> page = visitRecordMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
}
