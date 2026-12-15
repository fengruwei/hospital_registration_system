package com.hospital.registration.auth.application;

import com.hospital.registration.auth.application.dto.LoginCommand;
import com.hospital.registration.auth.application.dto.RegisterCommand;
import com.hospital.registration.auth.application.dto.LoginResult;
import com.hospital.registration.auth.domain.entity.User;
import com.hospital.registration.auth.domain.repository.RolePermissionRepository;
import com.hospital.registration.auth.domain.repository.UserRepository;
import com.hospital.registration.auth.domain.repository.TokenIssuer;
import com.hospital.registration.common.exception.BizException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 认证应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class AuthApplicationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RolePermissionRepository rolePermissionRepository;

    @Mock
    private TokenIssuer tokenIssuer;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthApplicationService authApplicationService;

    @Test
    @DisplayName("患者注册后绑定 PATIENT 角色")
    void register_assignsPatientRole() {
        RegisterCommand command = new RegisterCommand();
        command.setUsername("new_patient");
        command.setPassword("123456");
        command.setRealName("新患者");
        when(userRepository.findByUsername("new_patient")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("123456")).thenReturn("encoded-password");
        doAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(100L);
            return null;
        }).when(userRepository).save(any(User.class));

        authApplicationService.register(command);

        verify(userRepository).assignRole(100L, "PATIENT");
    }

    @Test
    @DisplayName("登录成功返回用户信息与 JWT")
    void login_success() {
        User user = user(4L, "patient_zhang", "encoded", 1);
        when(userRepository.findByUsername("patient_zhang"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("123456", "encoded")).thenReturn(true);
        when(rolePermissionRepository.findRoleCodesByUserId(4L))
                .thenReturn(java.util.List.of("PATIENT"));
        when(tokenIssuer.generate(4L, "patient_zhang", java.util.List.of("PATIENT")))
                .thenReturn("jwt-token");

        LoginCommand command = new LoginCommand();
        command.setUsername("patient_zhang");
        command.setPassword("123456");
        LoginResult result = authApplicationService.login(command);

        assertEquals("jwt-token", result.getToken());
        assertEquals("PATIENT", result.getRoles().get(0));
    }

    @Test
    @DisplayName("禁用账号拒绝登录")
    void login_disabledRejected() {
        User user = user(4L, "patient_zhang", "encoded", 0);
        when(userRepository.findByUsername("patient_zhang"))
                .thenReturn(Optional.of(user));
        LoginCommand command = new LoginCommand();
        command.setUsername("patient_zhang");
        command.setPassword("123456");

        BizException exception = assertThrows(BizException.class,
                () -> authApplicationService.login(command));
        assertEquals(403, exception.getCode());
        verify(tokenIssuer, never()).generate(any(), any(), any());
    }

    @Test
    @DisplayName("密码错误返回 401")
    void login_wrongPasswordRejected() {
        User user = user(4L, "patient_zhang", "encoded", 1);
        when(userRepository.findByUsername("patient_zhang"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("bad", "encoded")).thenReturn(false);
        LoginCommand command = new LoginCommand();
        command.setUsername("patient_zhang");
        command.setPassword("bad");

        BizException exception = assertThrows(BizException.class,
                () -> authApplicationService.login(command));
        assertEquals(401, exception.getCode());
    }

    @Test
    @DisplayName("重复用户名注册返回 409")
    void register_duplicateUsernameRejected() {
        RegisterCommand command = new RegisterCommand();
        command.setUsername("patient_zhang");
        command.setPassword("123456");
        command.setRealName("重复患者");
        when(userRepository.findByUsername("patient_zhang"))
                .thenReturn(Optional.of(new User()));

        BizException exception = assertThrows(BizException.class,
                () -> authApplicationService.register(command));
        assertEquals(409, exception.getCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("不存在的用户查询返回 404")
    void getById_missingUserRejected() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        BizException exception = assertThrows(BizException.class,
                () -> authApplicationService.getById(99L));
        assertEquals(404, exception.getCode());
    }

    private User user(Long id, String username, String password, int status) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setPassword(password);
        user.setRealName("测试用户");
        user.setStatus(status);
        return user;
    }
}
