package com.hospital.registration.auth.application;

import com.hospital.registration.auth.application.dto.RegisterCommand;
import com.hospital.registration.auth.domain.entity.User;
import com.hospital.registration.auth.domain.repository.RolePermissionRepository;
import com.hospital.registration.auth.domain.repository.UserRepository;
import com.hospital.registration.auth.domain.repository.TokenIssuer;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
}
