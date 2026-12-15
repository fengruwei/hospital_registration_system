package com.hospital.registration.auth.application;

import com.hospital.registration.auth.application.dto.SystemConfigUpdateCommand;
import com.hospital.registration.auth.domain.model.ConfigValueType;
import com.hospital.registration.auth.domain.model.SystemConfig;
import com.hospital.registration.auth.domain.model.SystemConfigKey;
import com.hospital.registration.auth.domain.repository.SystemConfigRepository;
import com.hospital.registration.common.exception.BizException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 系统参数应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class SystemConfigApplicationServiceTest {

    @Mock
    private SystemConfigRepository systemConfigRepository;

    @InjectMocks
    private SystemConfigApplicationService service;

    @Test
    @DisplayName("合法布尔参数可以更新")
    void update_acceptsValidBoolean() {
        when(systemConfigRepository.findByKey("registration.reminder-enabled"))
                .thenReturn(Optional.of(config(ConfigValueType.BOOLEAN)));
        when(systemConfigRepository.updateValue("registration.reminder-enabled", "false"))
                .thenReturn(1);

        SystemConfigUpdateCommand command = new SystemConfigUpdateCommand();
        command.setConfigValue("false");
        service.update("registration.reminder-enabled", command);

        verify(systemConfigRepository).updateValue("registration.reminder-enabled", "false");
    }

    @Test
    @DisplayName("非法布尔参数被拒绝")
    void update_rejectsInvalidBoolean() {
        when(systemConfigRepository.findByKey("registration.reminder-enabled"))
                .thenReturn(Optional.of(config(ConfigValueType.BOOLEAN)));

        SystemConfigUpdateCommand command = new SystemConfigUpdateCommand();
        command.setConfigValue("maybe");

        assertThrows(BizException.class,
                () -> service.update("registration.reminder-enabled", command));
    }

    @Test
    @DisplayName("参数缺失时使用枚举默认值")
    void getInt_usesDefaultWhenMissing() {
        when(systemConfigRepository.findByKey(SystemConfigKey.PAYMENT_TIMEOUT_MINUTES.getKey()))
                .thenReturn(Optional.empty());

        assertEquals(15,
                service.getInt(SystemConfigKey.PAYMENT_TIMEOUT_MINUTES));
    }

    @Test
    @DisplayName("查询小数参数并按类型解析")
    void getDecimal_readsConfiguredValue() {
        SystemConfig config = new SystemConfig();
        config.setConfigKey("schedule.default-reg-fee");
        config.setConfigValue("35.50");
        config.setValueType(ConfigValueType.DECIMAL);
        when(systemConfigRepository.findByKey("schedule.default-reg-fee"))
                .thenReturn(Optional.of(config));

        assertEquals(new BigDecimal("35.50"),
                service.getDecimal(SystemConfigKey.SCHEDULE_DEFAULT_REG_FEE));
    }

    @Test
    @DisplayName("查询布尔参数")
    void getBoolean_readsConfiguredValue() {
        SystemConfig config = new SystemConfig();
        config.setConfigKey("registration.reminder-enabled");
        config.setConfigValue("false");
        config.setValueType(ConfigValueType.BOOLEAN);
        when(systemConfigRepository.findByKey("registration.reminder-enabled"))
                .thenReturn(Optional.of(config));

        assertEquals(false,
                service.getBoolean(SystemConfigKey.VISIT_REMINDER_ENABLED));
    }

    private SystemConfig config(ConfigValueType type) {
        SystemConfig config = new SystemConfig();
        config.setConfigKey("registration.reminder-enabled");
        config.setConfigValue("true");
        config.setValueType(type);
        return config;
    }
}
