package com.hospital.registration.app.application;

import com.hospital.registration.app.application.dto.PasswordUpdateCommand;
import com.hospital.registration.app.application.dto.ProfileUpdateCommand;
import com.hospital.registration.app.application.dto.ProfileView;
import com.hospital.registration.auth.domain.entity.User;
import com.hospital.registration.auth.domain.repository.UserRepository;
import com.hospital.registration.auth.infrastructure.security.LoginUser;
import com.hospital.registration.auth.infrastructure.security.UserContext;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.domain.entity.Dept;
import com.hospital.registration.schedule.domain.entity.Doctor;
import com.hospital.registration.schedule.domain.repository.DeptRepository;
import com.hospital.registration.schedule.domain.repository.DoctorRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 个人信息应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class ProfileApplicationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private DeptRepository deptRepository;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @InjectMocks
    private ProfileApplicationService service;

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    @DisplayName("医生个人信息查询返回脱敏联系方式与医生档案")
    void getProfile_masksSensitiveFieldsForDoctor() {
        setLogin(2L, true);
        User user = user();
        Doctor doctor = doctor();
        Dept dept = new Dept();
        dept.setId(1L);
        dept.setDeptName("内科");
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(doctorRepository.findByUserId(2L)).thenReturn(doctor);
        when(deptRepository.findById(1L)).thenReturn(dept);

        ProfileView view = service.getProfile();

        assertEquals("138****0002", view.getMaskedPhone());
        assertEquals("内科", view.getDoctor().getDeptName());
    }

    @Test
    @DisplayName("医生修改个人信息时同步更新账号与医生档案")
    void update_updatesUserAndDoctorInOneUseCase() {
        setLogin(2L, true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user()));
        when(doctorRepository.findByUserId(2L)).thenReturn(doctor());

        ProfileUpdateCommand command = new ProfileUpdateCommand();
        command.setRealName("李医生");
        command.setTitle("主任医师");
        command.setSpecialty("心血管");
        command.setIntroduction("新的医生简介");

        service.update(command);

        verify(userRepository).save(any(User.class));
        verify(doctorRepository).save(any(Doctor.class));
    }

    @Test
    @DisplayName("原密码错误时拒绝修改密码")
    void updatePassword_rejectsWrongOldPassword() {
        setLogin(2L, false);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user()));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        PasswordUpdateCommand command = new PasswordUpdateCommand();
        command.setOldPassword("wrong");
        command.setNewPassword("654321");
        command.setConfirmPassword("654321");

        assertThrows(BizException.class, () -> service.updatePassword(command));
        verify(userRepository, never()).save(any());
    }

    private User user() {
        User user = new User();
        user.setId(2L);
        user.setUsername("doctor_li");
        user.setPassword("encoded");
        user.setRealName("李医生");
        user.setPhone("13800000002");
        return user;
    }

    private Doctor doctor() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        doctor.setUserId(2L);
        doctor.setDeptId(1L);
        doctor.setTitle("主治医师");
        doctor.setSpecialty("心内科");
        doctor.setIntroduction("医生简介");
        return doctor;
    }

    private void setLogin(Long userId, boolean doctor) {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(userId);
        loginUser.setUsername("doctor_li");
        loginUser.setRoles(List.of(doctor ? "DOCTOR" : "PATIENT"));
        UserContext.set(loginUser);
    }
}
