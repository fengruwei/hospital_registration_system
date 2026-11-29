package com.hospital.registration.registration.domain.service;

import com.hospital.registration.common.enums.RegStatus;
import com.hospital.registration.common.enums.CancelReason;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.registration.domain.entity.Registration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 挂号单状态机测试（C2 复杂度核心）。
 * <p>覆盖 7 状态合法迁移与非法迁移拦截。</p>
 */
class RegistrationStateMachineTest {

    private RegistrationStateMachine stateMachine;

    @BeforeEach
    void setUp() {
        stateMachine = new RegistrationStateMachine();
    }

    private Registration reg(int status) {
        Registration r = new Registration();
        r.setStatus(status);
        return r;
    }

    @Test
    @DisplayName("支付成功：待支付 → 待就诊")
    void onPaid_success() {
        Registration r = reg(RegStatus.PENDING_PAY.getCode());
        stateMachine.onPaid(r);
        assertEquals(RegStatus.PENDING_VISIT.getCode(), r.getStatus());
    }

    @Test
    @DisplayName("支付成功：非待支付状态应拦截")
    void onPaid_illegal() {
        Registration r = reg(RegStatus.PENDING_VISIT.getCode());
        assertThrows(BizException.class, () -> stateMachine.onPaid(r));
    }

    @Test
    @DisplayName("用户取消：待支付 → 已取消")
    void onCancelled_fromPendingPay() {
        Registration r = reg(RegStatus.PENDING_PAY.getCode());
        stateMachine.onCancelled(r);
        assertEquals(RegStatus.CANCELLED.getCode(), r.getStatus());
        assertEquals(CancelReason.USER_CANCELLED.getCode(), r.getCancelReason());
    }

    @Test
    @DisplayName("用户取消：待就诊 → 已取消")
    void onCancelled_fromPendingVisit() {
        Registration r = reg(RegStatus.PENDING_VISIT.getCode());
        stateMachine.onCancelled(r);
        assertEquals(RegStatus.CANCELLED.getCode(), r.getStatus());
    }

    @Test
    @DisplayName("用户取消：已完成状态应拦截")
    void onCancelled_illegal() {
        Registration r = reg(RegStatus.COMPLETED.getCode());
        assertThrows(BizException.class, () -> stateMachine.onCancelled(r));
    }

    @Test
    @DisplayName("报到：待就诊 → 已报到")
    void onCheckIn_success() {
        Registration r = reg(RegStatus.PENDING_VISIT.getCode());
        stateMachine.onCheckIn(r);
        assertEquals(RegStatus.CHECKED_IN.getCode(), r.getStatus());
    }

    @Test
    @DisplayName("报到：待支付状态应拦截")
    void onCheckIn_illegal() {
        Registration r = reg(RegStatus.PENDING_PAY.getCode());
        assertThrows(BizException.class, () -> stateMachine.onCheckIn(r));
    }

    @Test
    @DisplayName("就诊完成：已报到 → 已完成")
    void onCompleted_success() {
        Registration r = reg(RegStatus.CHECKED_IN.getCode());
        stateMachine.onCompleted(r);
        assertEquals(RegStatus.COMPLETED.getCode(), r.getStatus());
    }

    @Test
    @DisplayName("爽约：待就诊 → 爽约")
    void onNoShow_success() {
        Registration r = reg(RegStatus.PENDING_VISIT.getCode());
        stateMachine.onNoShow(r);
        assertEquals(RegStatus.NO_SHOW.getCode(), r.getStatus());
    }

    @Test
    @DisplayName("爽约：已报到状态应拦截")
    void onNoShow_illegal() {
        Registration r = reg(RegStatus.CHECKED_IN.getCode());
        assertThrows(BizException.class, () -> stateMachine.onNoShow(r));
    }

    @Test
    @DisplayName("停诊取消：待就诊 → 停诊取消")
    void onScheduleStopped_success() {
        Registration r = reg(RegStatus.PENDING_VISIT.getCode());
        stateMachine.onScheduleStopped(r);
        assertEquals(RegStatus.CANCELLED_STOP.getCode(), r.getStatus());
        assertEquals(CancelReason.DOCTOR_STOPPED.getCode(), r.getCancelReason());
    }

    @Test
    @DisplayName("停诊取消：待支付状态应拦截")
    void onScheduleStopped_fromPendingPay_illegal() {
        Registration r = reg(RegStatus.PENDING_PAY.getCode());
        assertThrows(BizException.class, () -> stateMachine.onScheduleStopped(r));
    }

    @Test
    @DisplayName("非法状态码解析应抛异常")
    void of_illegalCode() {
        assertThrows(IllegalArgumentException.class, () -> RegStatus.of(99));
    }
}
