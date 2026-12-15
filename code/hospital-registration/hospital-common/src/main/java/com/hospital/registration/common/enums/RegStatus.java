package com.hospital.registration.common.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * 挂号单状态枚举（7 状态状态机，对应运行视图 R4）。
 *
 * <p>状态流转：</p>
 * <pre>
 * 待支付(0) ──支付成功──▶ 待就诊(1) ──报到──▶ 已报到(2) ──就诊──▶ 已完成(3)
 *     │                     │                        │
 *     ├─超时未支付──▶ 已取消(4)  └─患者取消──▶ 已取消(4)   └─爽约──▶ 爽约(6)
 *     └─排班停诊──▶ 停诊取消(5)
 * </pre>
 */
@Getter
public enum RegStatus {

    /** 待支付 */
    PENDING_PAY(0, "待支付"),
    /** 待就诊 */
    PENDING_VISIT(1, "待就诊"),
    /** 已报到 */
    CHECKED_IN(2, "已报到"),
    /** 已完成 */
    COMPLETED(3, "已完成"),
    /** 已取消 */
    CANCELLED(4, "已取消"),
    /** 停诊取消 */
    CANCELLED_STOP(5, "停诊取消"),
    /** 爽约 */
    NO_SHOW(6, "爽约");

    private final int code;
    private final String desc;

    RegStatus(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static RegStatus of(int code) {
        return Arrays.stream(values())
                .filter(s -> s.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("非法挂号单状态: " + code));
    }

    /** 合法的取消前状态：待支付、待就诊 */
    private static final Set<RegStatus> CANCELLABLE = Set.of(PENDING_PAY, PENDING_VISIT);

    /** 合法的报到前状态：待就诊 */
    private static final Set<RegStatus> CHECKINNABLE = Set.of(PENDING_VISIT);

    /** 仍占用该排班名额的状态 */
    private static final Set<RegStatus> SCHEDULE_ACTIVE =
            Set.of(PENDING_PAY, PENDING_VISIT, CHECKED_IN);

    /** 判断当前状态是否可取消 */
    public boolean cancellable() {
        return CANCELLABLE.contains(this);
    }

    /** 判断当前状态是否可报到 */
    public boolean checkInnable() {
        return CHECKINNABLE.contains(this);
    }

    /**
     * 查询仍占用排班名额的状态编码。
     *
     * @return 状态编码列表
     */
    public static List<Integer> activeScheduleStatusCodes() {
        return SCHEDULE_ACTIVE.stream()
                .map(RegStatus::getCode)
                .sorted()
                .toList();
    }
}
