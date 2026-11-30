package com.hospital.registration.app.application;

import com.hospital.registration.app.application.dto.DoctorProfileView;
import com.hospital.registration.app.application.dto.PasswordUpdateCommand;
import com.hospital.registration.app.application.dto.ProfileUpdateCommand;
import com.hospital.registration.app.application.dto.ProfileView;
import com.hospital.registration.auth.domain.entity.User;
import com.hospital.registration.auth.domain.model.CurrentUser;
import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.auth.domain.repository.UserRepository;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.common.util.BizUtils;
import com.hospital.registration.schedule.domain.entity.Dept;
import com.hospital.registration.schedule.domain.entity.Doctor;
import com.hospital.registration.schedule.domain.repository.DeptRepository;
import com.hospital.registration.schedule.domain.repository.DoctorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 当前用户个人信息应用服务。
 */
@Service
@RequiredArgsConstructor
public class ProfileApplicationService {

    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final DeptRepository deptRepository;
    private final BCryptPasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 查询当前用户个人信息。
     *
     * @return 个人信息视图
     */
    public ProfileView getProfile() {
        CurrentUser currentUser = requireLoginUser();
        User user = requireUser(currentUser.userId());
        ProfileView view = new ProfileView();
        view.setUserId(user.getId());
        view.setUsername(user.getUsername());
        view.setRealName(user.getRealName());
        view.setMaskedPhone(BizUtils.maskPhone(user.getPhone()));
        view.setMaskedIdCard(BizUtils.maskIdCard(user.getIdCard()));
        view.setRoles(currentUser.roles());
        if (currentUser.hasRole("DOCTOR")) {
            view.setDoctor(toDoctorView(requireDoctor(user.getId())));
        }
        return view;
    }

    /**
     * 修改当前用户个人信息。
     *
     * @param command 修改命令
     */
    @Transactional
    public void update(ProfileUpdateCommand command) {
        CurrentUser currentUser = requireLoginUser();
        User user = requireUser(currentUser.userId());
        user.setRealName(command.getRealName().trim());
        if (command.getPhone() != null) {
            user.setPhone(normalizeContact(command.getPhone()));
        }
        if (command.getIdCard() != null) {
            user.setIdCard(normalizeContact(command.getIdCard()));
        }
        userRepository.save(user);

        if (currentUser.hasRole("DOCTOR")) {
            Doctor doctor = requireDoctor(user.getId());
            doctor.setTitle(normalizeText(command.getTitle()));
            doctor.setSpecialty(normalizeText(command.getSpecialty()));
            doctor.setIntroduction(normalizeText(command.getIntroduction()));
            doctorRepository.save(doctor);
        }
    }

    /**
     * 修改当前用户密码。
     *
     * @param command 密码修改命令
     */
    @Transactional
    public void updatePassword(PasswordUpdateCommand command) {
        CurrentUser currentUser = requireLoginUser();
        User user = requireUser(currentUser.userId());
        if (!passwordEncoder.matches(command.getOldPassword(), user.getPassword())) {
            throw BizException.of(400, "原密码不正确");
        }
        if (!command.getNewPassword().equals(command.getConfirmPassword())) {
            throw BizException.of(400, "两次输入的新密码不一致");
        }
        if (passwordEncoder.matches(command.getNewPassword(), user.getPassword())) {
            throw BizException.of(400, "新密码不能与原密码相同");
        }
        user.setPassword(passwordEncoder.encode(command.getNewPassword()));
        userRepository.save(user);
    }

    private DoctorProfileView toDoctorView(Doctor doctor) {
        DoctorProfileView view = new DoctorProfileView();
        view.setDoctorId(doctor.getId());
        view.setDeptId(doctor.getDeptId());
        Dept dept = deptRepository.findById(doctor.getDeptId());
        view.setDeptName(dept == null ? "" : dept.getDeptName());
        view.setTitle(doctor.getTitle());
        view.setSpecialty(doctor.getSpecialty());
        view.setIntroduction(doctor.getIntroduction());
        return view;
    }

    private CurrentUser requireLoginUser() {
        CurrentUser currentUser = currentUserProvider.currentUser();
        if (currentUser == null || currentUser.userId() == null) {
            throw BizException.of(401, "未登录");
        }
        return currentUser;
    }

    private User requireUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> BizException.of(404, "用户不存在"));
    }

    private Doctor requireDoctor(Long userId) {
        Doctor doctor = doctorRepository.findByUserId(userId);
        if (doctor == null) {
            throw BizException.of(404, "医生档案不存在");
        }
        return doctor;
    }

    private String normalizeContact(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private String normalizeText(String value) {
        return StringUtils.hasText(value) ? value.trim() : "";
    }
}
