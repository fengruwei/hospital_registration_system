package com.hospital.registration.registration.infrastructure.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hospital.registration.common.api.PageResult;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.registration.domain.entity.Payment;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.domain.repository.RegistrationApplicationRepository;
import com.hospital.registration.registration.infrastructure.mapper.PaymentMapper;
import com.hospital.registration.registration.infrastructure.mapper.RegistrationMapper;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.infrastructure.mapper.ScheduleMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 挂号核心用例仓储实现。
 */
@Repository
@RequiredArgsConstructor
public class RegistrationApplicationRepositoryImpl implements RegistrationApplicationRepository {

    private final RegistrationMapper registrationMapper;
    private final PaymentMapper paymentMapper;
    private final ScheduleMapper scheduleMapper;

    @Override
    public Schedule findSchedule(Long scheduleId) {
        return scheduleMapper.selectById(scheduleId);
    }

    @Override
    public Registration findRegistration(Long registrationId) {
        return registrationMapper.selectById(registrationId);
    }

    @Override
    public Registration findRegistrationByOrderNo(String orderNo) {
        List<Registration> list = registrationMapper.selectList(
                new LambdaQueryWrapper<Registration>()
                        .eq(Registration::getOrderNo, orderNo));
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public Registration findRegistrationByUserIdAndIdempotencyKey(
            Long userId, String idempotencyKey) {
        return registrationMapper.selectByIdempotencyKey(userId, idempotencyKey);
    }

    @Override
    public Registration findActiveByUserIdAndScheduleId(
            Long userId, Long scheduleId, List<Integer> activeStatuses) {
        List<Registration> list = registrationMapper.selectList(
                new LambdaQueryWrapper<Registration>()
                        .eq(Registration::getUserId, userId)
                        .eq(Registration::getScheduleId, scheduleId)
                        .in(Registration::getStatus, activeStatuses)
                        .orderByDesc(Registration::getId));
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public void insertRegistration(Registration registration) {
        registrationMapper.insert(registration);
    }

    @Override
    public void updateRegistrationWithVersion(Registration registration) {
        if (registrationMapper.updateWithVersion(registration) != 1) {
            throw BizException.of(409, "挂号单状态已变更，请重试");
        }
        registration.setVersion(registration.getVersion() + 1);
    }

    @Override
    public Payment findPaymentByOutTradeNo(String outTradeNo) {
        return paymentMapper.selectOne(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getOutTradeNo, outTradeNo));
    }

    @Override
    public Payment findPaymentByRegistrationId(Long registrationId) {
        List<Payment> list = paymentMapper.selectList(new LambdaQueryWrapper<Payment>()
                .eq(Payment::getRegistrationId, registrationId));
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public void insertPayment(Payment payment) {
        paymentMapper.insert(payment);
    }

    @Override
    public void updatePayment(Payment payment) {
        if (paymentMapper.updateById(payment) != 1) {
            throw BizException.of(409, "支付单状态已变更，请重试");
        }
    }

    @Override
    public List<Registration> findPendingBySchedule(
            Long scheduleId, List<Integer> statuses) {
        return registrationMapper.selectList(new LambdaQueryWrapper<Registration>()
                .eq(Registration::getScheduleId, scheduleId)
                .in(Registration::getStatus, statuses));
    }

    @Override
    public PageResult<Registration> page(long pageNum, long pageSize, Integer status) {
        LambdaQueryWrapper<Registration> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Registration::getStatus, status);
        }
        wrapper.orderByDesc(Registration::getCreateTime);
        Page<Registration> page = registrationMapper.selectPage(
                new Page<>(pageNum, pageSize), wrapper);
        return PageResult.of(
                page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
}
