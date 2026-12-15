package com.hospital.registration.registration.application;

import com.hospital.registration.auth.domain.model.CurrentUser;
import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.common.enums.PaymentStatus;
import com.hospital.registration.common.enums.PaymentCallbackResult;
import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.common.enums.CancelReason;
import com.hospital.registration.common.enums.ScheduleStatus;
import com.hospital.registration.common.event.PaymentSucceededEvent;
import com.hospital.registration.common.event.PaymentFailedEvent;
import com.hospital.registration.common.event.PaymentRefundedEvent;
import com.hospital.registration.common.event.RegistrationTimedOutEvent;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.common.util.BizUtils;
import com.hospital.registration.registration.application.dto.CreateRegistrationCommand;
import com.hospital.registration.registration.domain.entity.Payment;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.registration.domain.repository.RegistrationApplicationRepository;
import com.hospital.registration.registration.domain.repository.RegistrationUsageRepository;
import com.hospital.registration.registration.domain.service.RegistrationStateMachine;
import com.hospital.registration.registration.domain.service.SourceLockService;
import com.hospital.registration.schedule.domain.entity.Schedule;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 挂号应用服务（核心业务，C2/C3 复杂度）。
 * <p>事务边界在此层，号源锁定 + 挂号单创建 + 支付单创建在同一事务内。</p>
 */
@Service
@RequiredArgsConstructor
public class RegistrationApplicationService {

    private static final Pattern IDEMPOTENCY_KEY_PATTERN =
            Pattern.compile("[A-Za-z0-9._-]{16,64}");

    private final RegistrationApplicationRepository registrationRepository;
    private final SourceLockService sourceLockService;
    private final RegistrationStateMachine stateMachine;
    private final RegistrationUsageRepository registrationUsageRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 创建挂号：锁定号源 + 创建挂号单（待支付）+ 创建支付单。
     */
    @Transactional
    public Registration create(CreateRegistrationCommand command) {
        requireUserId(command.getUserId());
        String idempotencyKey = requireIdempotencyKey(command.getIdempotencyKey());
        Registration existing = registrationRepository
                .findRegistrationByUserIdAndIdempotencyKey(
                        command.getUserId(), idempotencyKey);
        if (existing != null) {
            if (!Objects.equals(existing.getScheduleId(), command.getScheduleId())) {
                throw BizException.of(409, "幂等键已用于其他排班");
            }
            return existing;
        }

        Schedule schedule = registrationRepository.findSchedule(command.getScheduleId());
        if (schedule == null || !Objects.equals(
                schedule.getStatus(), ScheduleStatus.NORMAL.getCode())) {
            throw BizException.of(404, "排班不存在或已停诊");
        }
        Registration active = registrationRepository.findActiveByUserIdAndScheduleId(
                command.getUserId(), command.getScheduleId(),
                RegStatus.activeScheduleStatusCodes());
        if (active != null) {
            throw BizException.of(409, "您已预约该排班，请勿重复提交");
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
        reg.setIdempotencyKey(idempotencyKey);
        reg.setStatus(RegStatus.PENDING_PAY.getCode());
        reg.setAmount(schedule.getRegFee());
        reg.setVersion(0);
        try {
            registrationRepository.insertRegistration(reg);
        } catch (DuplicateKeyException ex) {
            throw BizException.of(409, "预约请求重复或该排班已预约，请刷新后重试");
        }

        // 创建支付单
        Payment payment = new Payment();
        payment.setRegistrationId(reg.getId());
        // 模拟支付直接使用业务订单号，保证前端按 orderNo 支付时能定位支付单。
        payment.setOutTradeNo(reg.getOrderNo());
        payment.setAmount(schedule.getRegFee());
        payment.setStatus(PaymentStatus.PENDING.getCode());
        registrationRepository.insertPayment(payment);

        return reg;
    }

    /**
     * 模拟支付回调（幂等）：待支付 → 待就诊。
     * <p>幂等保证：out_trade_no 唯一，重复回调直接返回成功，不重复流转状态。</p>
     */
    @Transactional
    public void pay(String outTradeNo) {
        Payment payment = requirePayment(outTradeNo);
        Registration reg = requireRegistration(payment.getRegistrationId());
        requirePatientOwnership(reg);
        completePayment(payment, reg);
    }

    /**
     * 处理模拟支付结果回调。
     *
     * @param outTradeNo 支付单号
     * @param result 支付结果
     */
    @Transactional
    public void paymentCallback(String outTradeNo, PaymentCallbackResult result) {
        Payment payment = requirePayment(outTradeNo);
        Registration reg = requireRegistration(payment.getRegistrationId());
        if (result == PaymentCallbackResult.SUCCESS) {
            completePayment(payment, reg);
            return;
        }
        failPayment(payment, reg);
    }

    private void completePayment(Payment payment, Registration reg) {
        // 幂等：已成功直接返回
        if (payment.getStatus() == PaymentStatus.SUCCESS.getCode()) {
            return;
        }
        if (payment.getStatus() == PaymentStatus.CLOSED.getCode()
                || payment.getStatus() == PaymentStatus.REFUNDED.getCode()) {
            throw BizException.of(409, "支付单已关闭或已退款");
        }
        Schedule schedule = registrationRepository.findSchedule(reg.getScheduleId());
        if (schedule == null || schedule.getStatus() != ScheduleStatus.NORMAL.getCode()) {
            throw BizException.of(409, "排班已停诊，订单不可支付");
        }

        // 更新支付单
        payment.setStatus(PaymentStatus.SUCCESS.getCode());
        payment.setPayTime(LocalDateTime.now());
        registrationRepository.updatePayment(payment);

        // 状态机流转：待支付 → 待就诊
        stateMachine.onPaid(reg);
        updateRegistration(reg);
        sourceLockService.occupy(reg.getScheduleId(), reg.getSourceId());
        eventPublisher.publishEvent(new PaymentSucceededEvent(
                reg.getUserId(), reg.getId(), reg.getOrderNo(), reg.getAmount()));
    }

    private void failPayment(Payment payment, Registration reg) {
        if (payment.getStatus() == PaymentStatus.SUCCESS.getCode()
                || payment.getStatus() == PaymentStatus.FAILED.getCode()
                || payment.getStatus() == PaymentStatus.CLOSED.getCode()
                || payment.getStatus() == PaymentStatus.REFUNDED.getCode()) {
            return;
        }
        if (!Objects.equals(reg.getStatus(), RegStatus.PENDING_PAY.getCode())) {
            return;
        }
        payment.setStatus(PaymentStatus.FAILED.getCode());
        registrationRepository.updatePayment(payment);
        eventPublisher.publishEvent(new PaymentFailedEvent(
                reg.getUserId(), reg.getId(), reg.getOrderNo(), reg.getAmount()));
    }

    /**
     * 取消挂号（患者）：释放号源 + 状态流转 → 已取消。
     */
    @Transactional
    public void cancel(Long registrationId) {
        Registration reg = registrationRepository.findRegistration(registrationId);
        if (reg == null) {
            throw BizException.of(404, "挂号单不存在");
        }
        requirePatientOwnership(reg);
        int previousStatus = reg.getStatus();
        Payment payment = registrationRepository.findPaymentByRegistrationId(reg.getId());
        if (previousStatus == RegStatus.PENDING_VISIT.getCode()
                && (payment == null
                || payment.getStatus() != PaymentStatus.SUCCESS.getCode())) {
            throw BizException.of(409, "已支付订单的支付状态异常，无法取消");
        }
        stateMachine.onCancelled(reg);
        updateRegistration(reg);
        if (previousStatus == RegStatus.PENDING_VISIT.getCode()) {
            refundPayment(payment, reg);
        } else {
            closePayment(payment);
        }
        releaseSourceIfPresent(reg);
    }

    /**
     * 超时关闭待支付挂号单：关闭支付单、释放号源并发送超时通知。
     *
     * @param registrationId 挂号单 ID
     * @return 本次是否实际关闭
     */
    @Transactional
    public boolean expirePendingPayment(Long registrationId) {
        Registration reg = registrationRepository.findRegistration(registrationId);
        if (reg == null || !Objects.equals(reg.getStatus(), RegStatus.PENDING_PAY.getCode())) {
            return false;
        }
        Payment payment = registrationRepository.findPaymentByRegistrationId(reg.getId());
        if (payment != null
                && payment.getStatus() == PaymentStatus.SUCCESS.getCode()) {
            throw BizException.of(409, "待支付挂号单存在已成功支付记录，请人工核对");
        }
        stateMachine.onCancelled(reg, CancelReason.PAYMENT_TIMEOUT);
        updateRegistration(reg);
        closePayment(payment);
        releaseSourceIfPresent(reg);
        eventPublisher.publishEvent(new RegistrationTimedOutEvent(
                reg.getUserId(), reg.getId(), reg.getOrderNo()));
        return true;
    }

    /**
     * 停诊取消：将该排班下所有待就诊挂号单迁移为停诊取消。
     *
     * @param scheduleId 排班 ID
     * @return 处理的挂号单数量
     */
    @Transactional
    public int stopBySchedule(Long scheduleId) {
        java.util.List<Registration> registrations =
                registrationRepository.findPendingBySchedule(
                        scheduleId,
                        java.util.List.of(
                                RegStatus.PENDING_PAY.getCode(),
                                RegStatus.PENDING_VISIT.getCode()));
        for (Registration registration : registrations) {
            Payment payment = registrationRepository
                    .findPaymentByRegistrationId(registration.getId());
            if (registration.getStatus() == RegStatus.PENDING_PAY.getCode()) {
                stateMachine.onCancelled(registration, CancelReason.DOCTOR_STOPPED);
                closePayment(payment);
            } else {
                stateMachine.onScheduleStopped(registration);
                if (payment != null
                        && payment.getStatus() == PaymentStatus.SUCCESS.getCode()) {
                    refundPayment(payment, registration);
                }
            }
            invalidateSourceIfPresent(registration);
            updateRegistration(registration);
        }
        return registrations.size();
    }

    /**
     * 报到确认：待就诊 → 已报到。
     */
    @Transactional
    public void checkIn(Long registrationId) {
        Registration reg = registrationRepository.findRegistration(registrationId);
        if (reg == null) {
            throw BizException.of(404, "挂号单不存在");
        }
        requireDoctorOwnership(reg);
        stateMachine.onCheckIn(reg);
        updateRegistration(reg);
    }

    /**
     * 获取可完成就诊的挂号单并校验医生归属。
     *
     * @param registrationId 挂号单 ID
     * @return 已报到且属于当前医生的挂号单
     */
    public Registration requireForVisitCompletion(Long registrationId) {
        Registration reg = registrationRepository.findRegistration(registrationId);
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
        updateRegistration(reg);
    }

    /**
     * 按订单号查询挂号单。
     * <p>归属校验在应用层完成（不依赖 SQL 行级注入）：
     * 患者仅见本人、医生仅见自己出诊、管理员全量。</p>
     */
    public Registration getByOrderNo(String orderNo) {
        // 用 selectList（而非 selectOne）规避 selectOne 与数据权限插件组合时的参数错位；
        // 查询条件 orderNo 本身即精确，取第一条即可。
        Registration reg = registrationRepository.findRegistrationByOrderNo(orderNo);
        if (reg == null) {
            throw BizException.of(404, "挂号单不存在");
        }
        requireViewPermission(reg);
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
        CurrentUser currentUser = requireLoginUser();
        if (!currentUser.hasRole("DOCTOR")) {
            throw BizException.of(403, "仅医生可执行该操作");
        }
        if (currentUser.doctorId() == null
                || !currentUser.doctorId().equals(registration.getDoctorId())) {
            throw BizException.of(403, "无权操作他人挂号单");
        }
    }

    private Payment requirePayment(String outTradeNo) {
        Payment payment = registrationRepository.findPaymentByOutTradeNo(outTradeNo);
        if (payment == null) {
            throw BizException.of(404, "支付单不存在");
        }
        return payment;
    }

    private Registration requireRegistration(Long registrationId) {
        Registration registration = registrationRepository.findRegistration(registrationId);
        if (registration == null) {
            throw BizException.of(404, "挂号单不存在");
        }
        return registration;
    }

    private void requirePatientOwnership(Registration registration) {
        CurrentUser currentUser = requireLoginUser();
        if (!currentUser.hasRole("PATIENT")
                || !currentUser.userId().equals(registration.getUserId())) {
            throw BizException.of(403, "无权操作他人挂号单");
        }
    }

    private void requireViewPermission(Registration registration) {
        CurrentUser currentUser = requireLoginUser();
        if (currentUser.hasRole("ADMIN")) {
            return;
        }
        if (currentUser.hasRole("PATIENT")
                && currentUser.userId().equals(registration.getUserId())) {
            return;
        }
        if (currentUser.hasRole("DOCTOR")
                && currentUser.doctorId() != null
                && currentUser.doctorId().equals(registration.getDoctorId())) {
            return;
        }
        throw BizException.of(403, "无权查看他人挂号单");
    }

    private CurrentUser requireLoginUser() {
        CurrentUser currentUser = currentUserProvider.currentUser();
        if (currentUser == null || currentUser.userId() == null) {
            throw BizException.of(401, "未登录");
        }
        return currentUser;
    }

    private void updateRegistration(Registration registration) {
        registrationRepository.updateRegistrationWithVersion(registration);
    }

    private void closePayment(Payment payment) {
        if (payment == null) {
            return;
        }
        if (payment.getStatus() == PaymentStatus.SUCCESS.getCode()) {
            throw BizException.of(409, "支付单已成功，不能关闭");
        }
        if (payment.getStatus() == PaymentStatus.CLOSED.getCode()
                || payment.getStatus() == PaymentStatus.REFUNDED.getCode()) {
            return;
        }
        payment.setStatus(PaymentStatus.CLOSED.getCode());
        registrationRepository.updatePayment(payment);
    }

    private void refundPayment(Payment payment, Registration registration) {
        if (payment == null || payment.getStatus() != PaymentStatus.SUCCESS.getCode()) {
            throw BizException.of(409, "支付单状态不支持退款");
        }
        payment.setStatus(PaymentStatus.REFUNDED.getCode());
        payment.setRefundTime(LocalDateTime.now());
        registrationRepository.updatePayment(payment);
        eventPublisher.publishEvent(new PaymentRefundedEvent(
                registration.getUserId(), registration.getId(),
                registration.getOrderNo(), registration.getAmount()));
    }

    private void releaseSourceIfPresent(Registration registration) {
        if (registration.getSourceId() != null) {
            sourceLockService.release(
                    registration.getScheduleId(), registration.getSourceId());
        }
    }

    private void invalidateSourceIfPresent(Registration registration) {
        if (registration.getSourceId() != null) {
            sourceLockService.invalidate(
                    registration.getScheduleId(), registration.getSourceId());
        }
    }

    private void requireUserId(Long userId) {
        if (userId == null) {
            throw BizException.of(401, "未登录");
        }
    }

    private String requireIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null
                || !IDEMPOTENCY_KEY_PATTERN.matcher(idempotencyKey.trim()).matches()) {
            throw BizException.of(400, "缺少或非法的 Idempotency-Key");
        }
        return idempotencyKey.trim();
    }

    /**
     * 分页查询挂号单列表。
     * <p>行级隔离由数据权限插件自动生效：患者见本人、医生见自己出诊、管理员全量。</p>
     *
     * @param status 可选状态筛选
     */
    public com.hospital.registration.common.api.PageResult<Registration> page(
            long pageNum, long pageSize, Integer status) {
        return registrationRepository.page(pageNum, pageSize, status);
    }
}
