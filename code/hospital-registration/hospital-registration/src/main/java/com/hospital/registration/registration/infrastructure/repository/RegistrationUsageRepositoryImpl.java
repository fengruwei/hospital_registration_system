package com.hospital.registration.registration.infrastructure.repository;

import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.registration.domain.repository.RegistrationUsageRepository;
import com.hospital.registration.registration.infrastructure.mapper.RegistrationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * 排班挂号占用查询仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class RegistrationUsageRepositoryImpl implements RegistrationUsageRepository {

    private final RegistrationMapper registrationMapper;

    @Override
    public long countBlockingByScheduleId(Long scheduleId) {
        return registrationMapper.countBlockingByScheduleId(
                scheduleId,
                RegStatus.CANCELLED.getCode(),
                RegStatus.CANCELLED_STOP.getCode());
    }
}
