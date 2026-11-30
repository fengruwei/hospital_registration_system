package com.hospital.registration.registration.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.domain.repository.RegistrationTaskRepository;
import com.hospital.registration.registration.infrastructure.mapper.RegistrationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 后台任务挂号单仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class RegistrationTaskRepositoryImpl implements RegistrationTaskRepository {

    private final RegistrationMapper registrationMapper;

    @Override
    public List<Registration> findPendingVisitByScheduleIds(List<Long> scheduleIds) {
        if (scheduleIds.isEmpty()) {
            return List.of();
        }
        return registrationMapper.selectList(new LambdaQueryWrapper<Registration>()
                .in(Registration::getScheduleId, scheduleIds)
                .eq(Registration::getStatus, RegStatus.PENDING_VISIT.getCode()));
    }

    @Override
    public List<Registration> findPendingPayCreatedBefore(LocalDateTime deadline) {
        return registrationMapper.selectList(new LambdaQueryWrapper<Registration>()
                .eq(Registration::getStatus, RegStatus.PENDING_PAY.getCode())
                .lt(Registration::getCreateTime, deadline));
    }

    @Override
    public List<Registration> findAllPendingVisit() {
        return registrationMapper.selectList(new LambdaQueryWrapper<Registration>()
                .eq(Registration::getStatus, RegStatus.PENDING_VISIT.getCode()));
    }

    @Override
    public List<Registration> findStoppedBySchedule(
            Long scheduleId, String cancelReason,
            int cancelledStatus, int cancelledStopStatus) {
        return registrationMapper.selectStoppedBySchedule(
                scheduleId, cancelReason, cancelledStatus, cancelledStopStatus);
    }

    @Override
    public void updateStatusWithVersion(Registration registration) {
        if (registrationMapper.updateWithVersion(registration) != 1) {
            throw BizException.of(409, "挂号单状态已变更，请重试");
        }
        registration.setVersion(registration.getVersion() + 1);
    }
}
