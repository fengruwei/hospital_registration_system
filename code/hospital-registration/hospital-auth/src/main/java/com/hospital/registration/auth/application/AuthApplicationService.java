package com.hospital.registration.auth.application;

import com.hospital.registration.auth.application.dto.LoginCommand;
import com.hospital.registration.auth.application.dto.LoginResult;
import com.hospital.registration.auth.application.dto.RegisterCommand;
import com.hospital.registration.auth.domain.entity.User;
import com.hospital.registration.auth.domain.repository.RolePermissionRepository;
import com.hospital.registration.auth.domain.repository.TokenIssuer;
import com.hospital.registration.auth.domain.repository.UserRepository;
import com.hospital.registration.common.enums.UserType;
import com.hospital.registration.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 认证应用服务：登录、注册、鉴权。
 * <p>事务边界在 application 层（V7 规范）。</p>
 */
@Service
@RequiredArgsConstructor
public class AuthApplicationService {

    private static final String PATIENT_ROLE_CODE = "PATIENT";

    private final UserRepository userRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final TokenIssuer tokenIssuer;
    private final BCryptPasswordEncoder passwordEncoder;

    /**
     * 用户登录，返回 JWT Token。
     */
    public LoginResult login(LoginCommand command) {
        User user = userRepository.findByUsername(command.getUsername())
                .orElseThrow(() -> BizException.of(401, "用户名或密码错误"));
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw BizException.of(403, "账号已被禁用");
        }
        if (!passwordEncoder.matches(command.getPassword(), user.getPassword())) {
            throw BizException.of(401, "用户名或密码错误");
        }
        List<String> roles = rolePermissionRepository.findRoleCodesByUserId(user.getId());
        String token = tokenIssuer.generate(user.getId(), user.getUsername(), roles);
        return new LoginResult(token, user.getId(), user.getUsername(), user.getRealName(), roles);
    }

    /**
     * 患者注册（默认分配 PATIENT 角色）。
     */
    @Transactional
    public void register(RegisterCommand command) {
        userRepository.findByUsername(command.getUsername()).ifPresent(u -> {
            throw BizException.of(409, "用户名已存在");
        });
        User user = new User();
        user.setUsername(command.getUsername());
        user.setPassword(passwordEncoder.encode(command.getPassword()));
        user.setRealName(command.getRealName());
        user.setPhone(command.getPhone());
        user.setUserType(UserType.PATIENT.getCode());
        user.setStatus(1);
        userRepository.save(user);
        userRepository.assignRole(user.getId(), PATIENT_ROLE_CODE);
    }

    /**
     * 获取当前登录用户信息（供前端 /me 接口）。
     */
    public User getById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> BizException.of(404, "用户不存在"));
    }
}
