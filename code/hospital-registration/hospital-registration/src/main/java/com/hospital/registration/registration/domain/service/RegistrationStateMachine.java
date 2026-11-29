package com.hospital.registration.registration.domain.service;

import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.common.enums.CancelReason;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.registration.domain.entity.Registration;
import org.springframework.stereotype.Component;

/**
 * 挂号单状态机（领域服务，C2 复杂度核心）。
 *
 * <p>合法状态流转（详见运行视图 R4）：</p>
 * <pre>
 * 待支付(0) → 待就诊(1)    支付成功
 * 待支付(0) → 已取消(4)    超时未支付 / 用户取消 / 医生停诊
 * 待就诊(1) → 已报到(2)    报到
 * 待就诊(1) → 已取消(4)    用户取消
 * 待就诊(1) → 停诊取消(5)  排班停诊
 * 待就诊(1) → 爽约(6)      未按时报到
 * 已报到(2) → 已完成(3)    就诊完成
 * </pre>
 */
@Component
public class RegistrationStateMachine {

    /**
     * 支付成功：待支付 → 待就诊。
     */
    public void onPaid(Registration reg) {
        requireStatus(reg, RegStatus.PENDING_PAY, "仅待支付状态可支付");
        reg.setStatus(RegStatus.PENDING_VISIT.getCode());
    }

    /**
     * 用户取消：待支付/待就诊 → 已取消。
     */
    public void onCancelled(Registration reg) {
        onCancelled(reg, CancelReason.USER_CANCELLED);
    }

    /**
     * 取消挂号：待支付/待就诊 → 已取消。
     *
     * @param reg 挂号单
     * @param reason 取消原因
     */
    public void onCancelled(Registration reg, CancelReason reason) {
        if (!RegStatus.of(reg.getStatus()).cancellable()) {
            throw BizException.of(409, "当前状态不可取消");
        }
        reg.setStatus(RegStatus.CANCELLED.getCode());
        reg.setCancelReason(reason.getCode());
    }

    /**
     * 停诊取消：待就诊 → 停诊取消。
     */
    public void onScheduleStopped(Registration reg) {
        requireStatus(reg, RegStatus.PENDING_VISIT, "仅待就诊状态可停诊取消");
        reg.setStatus(RegStatus.CANCELLED_STOP.getCode());
        reg.setCancelReason(CancelReason.DOCTOR_STOPPED.getCode());
    }

    /**
     * 报到：待就诊 → 已报到。
     */
    public void onCheckIn(Registration reg) {
        requireStatus(reg, RegStatus.PENDING_VISIT, "仅待就诊状态可报到");
        reg.setStatus(RegStatus.CHECKED_IN.getCode());
    }

    /**
     * 就诊完成：已报到 → 已完成。
     */
    public void onCompleted(Registration reg) {
        requireStatus(reg, RegStatus.CHECKED_IN, "仅已报到状态可完成就诊");
        reg.setStatus(RegStatus.COMPLETED.getCode());
    }

    /**
     * 爽约：待就诊 → 爽约（未按时报到）。
     */
    public void onNoShow(Registration reg) {
        requireStatus(reg, RegStatus.PENDING_VISIT, "仅待就诊状态可标记爽约");
        reg.setStatus(RegStatus.NO_SHOW.getCode());
    }

    private void requireStatus(Registration reg, RegStatus expected, String message) {
        if (reg.getStatus() == null || reg.getStatus() != expected.getCode()) {
            throw BizException.of(409, message);
        }
    }
}
