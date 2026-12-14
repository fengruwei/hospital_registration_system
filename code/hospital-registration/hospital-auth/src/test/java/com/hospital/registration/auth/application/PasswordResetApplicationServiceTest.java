package com.hospital.registration.auth.application;

import com.hospital.registration.auth.application.dto.PasswordResetConfirmCommand;
import com.hospital.registration.auth.domain.entity.User;
import com.hospital.registration.auth.domain.repository.PasswordResetCodeRepository;
import com.hospital.registration.auth.domain.repository.PasswordResetCodeSender;
import com.hospital.registration.auth.domain.repository.UserRepository;
import com.hospital.registration.common.exception.BizException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Duration;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 密码重置应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class PasswordResetApplicationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetCodeRepository passwordResetCodeRepository;

    @Mock
    private PasswordResetCodeSender passwordResetCodeSender;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private PasswordResetApplicationService service;

    @Test
    @DisplayName("存在账号时生成 6 位验证码并写入 Redis 仓储")
    void request_existingUserStoresCode() {
        User user = new User();
        user.setPhone("138****0004");
        when(userRepository.findByUsername("patient_zhang"))
                .thenReturn(Optional.of(user));

        service.request(" patient_zhang ");

        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(passwordResetCodeRepository).save(
                eq("patient_zhang"), codeCaptor.capture(), eq(Duration.ofMinutes(5)));
        verify(passwordResetCodeSender).send(
                "patient_zhang", "138****0004", codeCaptor.getValue(), Duration.ofMinutes(5));
        assertEquals(6, codeCaptor.getValue().length());
    }

    @Test
    @DisplayName("账号不存在时不写入验证码")
    void request_unknownUserDoesNotStoreCode() {
        when(userRepository.findByUsername("missing")).thenReturn(Optional.empty());

        service.request("missing");

        verify(passwordResetCodeRepository, never()).save(any(), any(), any());
    }

    @Test
    @DisplayName("正确验证码重置密码并更新 BCrypt 哈希")
    void confirm_success() {
        User user = new User();
        user.setId(4L);
        user.setPassword("old-hash");
        when(userRepository.findByUsername("patient_zhang"))
                .thenReturn(Optional.of(user));
        when(passwordResetCodeRepository.consume("patient_zhang"))
                .thenReturn(Optional.of("123456"));
        when(passwordEncoder.encode("654321")).thenReturn("new-hash");

        service.confirm(command("123456", "654321", "654321"));

        assertEquals("new-hash", user.getPassword());
        verify(userRepository).save(user);
    }

    @Test
    @DisplayName("错误验证码不重置密码")
    void confirm_wrongCodeRejected() {
        User user = new User();
        when(userRepository.findByUsername("patient_zhang"))
                .thenReturn(Optional.of(user));
        when(passwordResetCodeRepository.consume("patient_zhang"))
                .thenReturn(Optional.of("123456"));

        assertThrows(BizException.class,
                () -> service.confirm(command("000000", "654321", "654321")));

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("两次新密码不一致时不消费验证码")
    void confirm_passwordMismatchRejectedBeforeConsume() {
        assertThrows(BizException.class,
                () -> service.confirm(command("123456", "654321", "654322")));

        verify(passwordResetCodeRepository, never()).consume(any());
    }

    private PasswordResetConfirmCommand command(String code,
                                                String newPassword,
                                                String confirmPassword) {
        PasswordResetConfirmCommand command = new PasswordResetConfirmCommand();
        command.setUsername("patient_zhang");
        command.setCode(code);
        command.setNewPassword(newPassword);
        command.setConfirmPassword(confirmPassword);
        return command;
    }
}
