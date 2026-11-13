package com.hospital.registration.auth.domain.model;

/**
 * 系统参数键及其默认值。
 */
public enum SystemConfigKey {

    SCHEDULE_DEFAULT_TOTAL_NUM("schedule.default-total-num", "20"),
    SCHEDULE_DEFAULT_REG_FEE("schedule.default-reg-fee", "20.00"),
    PAYMENT_TIMEOUT_MINUTES("registration.payment-timeout-minutes", "15"),
    VISIT_REMINDER_ENABLED("registration.reminder-enabled", "true");

    private final String key;
    private final String defaultValue;

    SystemConfigKey(String key, String defaultValue) {
        this.key = key;
        this.defaultValue = defaultValue;
    }

    /**
     * 获取参数键。
     *
     * @return 参数键
     */
    public String getKey() {
        return key;
    }

    /**
     * 获取默认值。
     *
     * @return 默认值
     */
    public String getDefaultValue() {
        return defaultValue;
    }
}
