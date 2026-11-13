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

    private SystemConfig config(ConfigValueType type) {
        SystemConfig config = new SystemConfig();
        config.setConfigKey("registration.reminder-enabled");
        config.setConfigValue("true");
        config.setValueType(type);
        return config;
    }
}
