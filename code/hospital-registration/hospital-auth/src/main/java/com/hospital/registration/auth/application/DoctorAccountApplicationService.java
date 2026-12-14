package com.hospital.registration.auth.application;

import com.hospital.registration.auth.application.dto.DoctorAccountCommand;
import com.hospital.registration.auth.application.dto.DoctorAccountUpdateCommand;
import com.hospital.registration.auth.domain.entity.User;
import com.hospital.registration.auth.domain.repository.UserRepository;
import com.hospital.registration.common.enums.EnableStatus;
import com.hospital.registration.common.enums.UserType;
import com.hospital.registration.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 医生账号应用服务：维护医生登录账号与角色绑定。
 */
@Service
@RequiredArgsConstructor
public class DoctorAccountApplicationService {

    private static final String DOCTOR_ROLE_CODE = "DOCTOR";

    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    /**
     * 判断登录账号是否已存在。
     */
    public boolean usernameExists(String username) {
        return userRepository.findByUsername(username.trim()).isPresent();
    }

    /**
     * 创建医生登录账号并绑定 DOCTOR 角色。
     */
    @Transactional
    public Long createDoctorAccount(DoctorAccountCommand command) {
        String username = command.getUsername().trim();
        if (userRepository.findByUsername(username).isPresent()) {
            throw BizException.of(409, "登录账号已存在");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(command.getPassword()));
        user.setRealName(command.getRealName().trim());
        user.setPhone(normalize(command.getPhone()));
        user.setUserType(UserType.DOCTOR.getCode());
        user.setStatus(EnableStatus.ENABLED.getCode());
        userRepository.save(user);
        userRepository.assignRole(user.getId(), DOCTOR_ROLE_CODE);
        return user.getId();
    }

    /**
     * 更新医生登录账号；密码为空时保持原密码。
     */
    @Transactional
    public void updateDoctorAccount(Long userId, DoctorAccountUpdateCommand command) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> BizException.of(404, "医生登录账号不存在"));
        user.setRealName(command.getRealName().trim());
        if (command.getPhone() != null) {
            user.setPhone(normalize(command.getPhone()));
        }
        user.setStatus(command.getStatus());
        if (StringUtils.hasText(command.getPassword())) {
            user.setPassword(passwordEncoder.encode(command.getPassword()));
        }
        userRepository.save(user);
    }

    /**
     * 停用医生登录账号。
     */
    @Transactional
    public void disableDoctorAccount(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> BizException.of(404, "医生登录账号不存在"));
        user.setStatus(EnableStatus.DISABLED.getCode());
        userRepository.save(user);
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
