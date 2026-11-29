package com.hospital.registration.registration.application;

import com.hospital.registration.common.enums.PaymentStatus;
import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.common.enums.CancelReason;
import com.hospital.registration.common.enums.ScheduleStatus;
import com.hospital.registration.common.enums.SourceStatus;
import com.hospital.registration.common.event.PaymentSucceededEvent;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.common.util.BizUtils;
import com.hospital.registration.registration.application.dto.CreateRegistrationCommand;
import com.hospital.registration.registration.domain.entity.Payment;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.domain.repository.RegistrationUsageRepository;
import com.hospital.registration.registration.domain.service.RegistrationStateMachine;
import com.hospital.registration.registration.domain.service.SourceLockService;
import com.hospital.registration.registration.infrastructure.mapper.PaymentMapper;
import com.hospital.registration.registration.infrastructure.mapper.RegistrationMapper;
import com.hospital.registration.schedule.domain.entity.Schedule;
import com.hospital.registration.schedule.infrastructure.mapper.ScheduleMapper;
import com.hospital.registration.schedule.infrastructure.mapper.SourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 挂号应用服务（核心业务，C2/C3 复杂度）。
 * <p>事务边界在此层，号源锁定 + 挂号单创建 + 支付单创建在同一事务内。</p>
 */
@Service
@RequiredArgsConstructor
public class RegistrationApplicationService {

    private final RegistrationMapper registrationMapper;
    private final PaymentMapper paymentMapper;
    private final ScheduleMapper scheduleMapper;
    private final SourceMapper sourceMapper;
    private final SourceLockService sourceLockService;
    private final RegistrationStateMachine stateMachine;
    private final RegistrationUsageRepository registrationUsageRepository;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * 创建挂号：锁定号源 + 创建挂号单（待支付）+ 创建支付单。
     */
    @Transactional
    public Registration create(CreateRegistrationCommand command) {
        Schedule schedule = scheduleMapper.selectById(command.getScheduleId());
        if (schedule == null || schedule.getStatus() != 0) {
            throw BizException.of(404, "排班不存在或已停诊");
        }

        // 锁定号源（Redis + DB 双保险）
        Long sourceId = sourceLockService.lock(schedule.getId());

        // 创建挂号单（待支付）
        Registration reg = new Registration();
        reg.setUserId(command.getUserId());
        reg.setScheduleId(schedule.getId());
        reg.setSourceId(sourceId);
        reg.setDoctorId(schedule.getDoctorId());
        reg.setOrderNo(BizUtils.genOrderNo());
        reg.setStatus(RegStatus.PENDING_PAY.getCode());
        reg.setAmount(schedule.getRegFee());
        reg.setVersion(0);
        registrationMapper.insert(reg);

        // 创建支付单
        Payment payment = new Payment();
        payment.setRegistrationId(reg.getId());
        // 模拟支付直接使用业务订单号，保证前端按 orderNo 支付时能定位支付单。
        payment.setOutTradeNo(reg.getOrderNo());
        payment.setAmount(schedule.getRegFee());
        payment.setStatus(PaymentStatus.PENDING.getCode());
        paymentMapper.insert(payment);

        return reg;
    }

    /**
     * 模拟支付回调（幂等）：待支付 → 待就诊。
     * <p>幂等保证：out_trade_no 唯一，重复回调直接返回成功，不重复流转状态。</p>
     */
    @Transactional
    public void pay(String outTradeNo) {
        Payment payment = paymentMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Payment>()
                        .eq(Payment::getOutTradeNo, outTradeNo));
        if (payment == null) {
            throw BizException.of(404, "支付单不存在");
        }
        // 幂等：已成功直接返回
        if (payment.getStatus() == PaymentStatus.SUCCESS.getCode()) {
            return;
        }
        Registration reg = registrationMapper.selectById(payment.getRegistrationId());
        if (reg == null) {
            throw BizException.of(404, "挂号单不存在");
        }
        Schedule schedule = scheduleMapper.selectById(reg.getScheduleId());
        if (schedule == null || schedule.getStatus() != ScheduleStatus.NORMAL.getCode()) {
            throw BizException.of(409, "排班已停诊，订单不可支付");
        }

        // 更新支付单
        payment.setStatus(PaymentStatus.SUCCESS.getCode());
        payment.setPayTime(LocalDateTime.now());
        paymentMapper.updateById(payment);

        // 状态机流转：待支付 → 待就诊
        stateMachine.onPaid(reg);
        registrationMapper.updateById(reg);
        eventPublisher.publishEvent(new PaymentSucceededEvent(
                reg.getUserId(), reg.getId(), reg.getOrderNo(), reg.getAmount()));
    }

    /**
     * 取消挂号（患者）：释放号源 + 状态流转 → 已取消。
     */
    @Transactional
    public void cancel(Long registrationId) {
        Registration reg = registrationMapper.selectById(registrationId);
        if (reg == null) {
            throw BizException.of(404, "挂号单不存在");
        }
        stateMachine.onCancelled(reg);
        registrationMapper.updateById(reg);
        // 释放号源
        sourceLockService.release(reg.getScheduleId(), reg.getSourceId());
    }

    /**
     * 停诊取消：将该排班下所有待就诊挂号单迁移为停诊取消。
     *
     * @param scheduleId 排班 ID
     * @return 处理的挂号单数量
     */
    @Transactional
    public int stopBySchedule(Long scheduleId) {
        java.util.List<Registration> registrations = registrationMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Registration>()
                        .eq(Registration::getScheduleId, scheduleId)
                        .in(Registration::getStatus,
                                RegStatus.PENDING_PAY.getCode(),
                                RegStatus.PENDING_VISIT.getCode()));
        for (Registration registration : registrations) {
            if (registration.getStatus() == RegStatus.PENDING_PAY.getCode()) {
                stateMachine.onCancelled(registration, CancelReason.DOCTOR_STOPPED);
            } else {
                stateMachine.onScheduleStopped(registration);
            }
            registrationMapper.updateById(registration);
        }
        return registrations.size();
    }

    /**
     * 报到确认：待就诊 → 已报到。
     */
    @Transactional
    public void checkIn(Long registrationId) {
        Registration reg = registrationMapper.selectById(registrationId);
        if (reg == null) {
            throw BizException.of(404, "挂号单不存在");
        }
        requireDoctorOwnership(reg);
        stateMachine.onCheckIn(reg);
        registrationMapper.updateById(reg);
    }

    /**
     * 获取可完成就诊的挂号单并校验医生归属。
     *
     * @param registrationId 挂号单 ID
     * @return 已报到且属于当前医生的挂号单
     */
    public Registration requireForVisitCompletion(Long registrationId) {
        Registration reg = registrationMapper.selectById(registrationId);
        if (reg == null) {
            throw BizException.of(404, "挂号单不存在");
        }
        requireDoctorOwnership(reg);
        if (reg.getStatus() == null
                || reg.getStatus() != RegStatus.CHECKED_IN.getCode()) {
            throw BizException.of(409, "仅已报到状态可完成就诊");
        }
        return reg;
    }

    /**
     * 就诊完成：已报到 → 已完成。
     *
     * @param registrationId 挂号单 ID
     */
    @Transactional
    public void complete(Long registrationId) {
        Registration reg = requireForVisitCompletion(registrationId);
        stateMachine.onCompleted(reg);
        registrationMapper.updateById(reg);
    }

    /**
     * 按订单号查询挂号单。
     * <p>归属校验在应用层完成（不依赖 SQL 行级注入）：
     * 患者仅见本人、医生仅见自己出诊、管理员全量。</p>
     */
    public Registration getByOrderNo(String orderNo) {
        // 用 selectList（而非 selectOne）规避 selectOne 与数据权限插件组合时的参数错位；
        // 查询条件 orderNo 本身即精确，取第一条即可。
        java.util.List<Registration> list = registrationMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Registration>()
                        .eq(Registration::getOrderNo, orderNo));
        Registration reg = list.isEmpty() ? null : list.get(0);
        if (reg == null) {
            throw BizException.of(404, "挂号单不存在");
        }
        // 行级归属校验（应用层兜底，避免按订单号越权）
        com.hospital.registration.auth.infrastructure.security.LoginUser user =
                com.hospital.registration.auth.infrastructure.security.UserContext.get();
        if (user != null && !user.isAdmin()) {
            if (user.isPatient() && !reg.getUserId().equals(user.getUserId())) {
                throw BizException.of(403, "无权查看他人挂号单");
            }
            if (user.isDoctor() && !reg.getDoctorId().equals(user.getDoctorId())) {
                throw BizException.of(403, "无权查看他人挂号单");
            }
        }
        return reg;
    }

    /**
     * 判断排班是否存在阻止结构性修改的有效挂号单。
     *
     * @param scheduleId 排班 ID
     * @return 是否存在有效挂号单
     */
    public boolean hasBlockingRegistration(Long scheduleId) {
        return registrationUsageRepository.countBlockingByScheduleId(scheduleId) > 0;
    }

    private void requireDoctorOwnership(Registration registration) {
        com.hospital.registration.auth.infrastructure.security.LoginUser loginUser =
                com.hospital.registration.auth.infrastructure.security.UserContext.get();
        if (loginUser == null || !loginUser.isDoctor()) {
            throw BizException.of(403, "仅医生可执行该操作");
        }
        if (loginUser.getDoctorId() == null
                || !loginUser.getDoctorId().equals(registration.getDoctorId())) {
            throw BizException.of(403, "无权操作他人挂号单");
        }
    }

    /**
     * 分页查询挂号单列表。
     * <p>行级隔离由数据权限插件自动生效：患者见本人、医生见自己出诊、管理员全量。</p>
     *
     * @param status 可选状态筛选
     */
    public com.hospital.registration.common.api.PageResult<Registration> page(
            long pageNum, long pageSize, Integer status) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Registration> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Registration::getStatus, status);
        }
        wrapper.orderByDesc(Registration::getCreateTime);
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<Registration> page =
                registrationMapper.selectPage(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNum, pageSize), wrapper);
        return com.hospital.registration.common.api.PageResult.of(
                page.getRecords(), page.getTotal(), page.getCurrent(), page.getSize());
    }
}
