package com.hospital.registration.schedule.application;

import com.hospital.registration.auth.application.DoctorAccountApplicationService;
import com.hospital.registration.auth.application.dto.DoctorAccountUpdateCommand;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.application.dto.DoctorCreateCommand;
import com.hospital.registration.schedule.application.dto.DoctorUpdateCommand;
import com.hospital.registration.schedule.domain.entity.Dept;
import com.hospital.registration.schedule.domain.entity.Doctor;
import com.hospital.registration.schedule.domain.repository.DeptRepository;
import com.hospital.registration.schedule.domain.repository.DoctorRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 医生管理应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class DoctorAdminApplicationServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private DeptRepository deptRepository;

    @Mock
    private DoctorAccountApplicationService doctorAccountApplicationService;

    @InjectMocks
    private DoctorAdminApplicationService service;

    @Test
    @DisplayName("新增医生时登录账号重复返回 409")
    void create_rejectDuplicateUsername() {
        DoctorCreateCommand command = validCreateCommand();
        when(deptRepository.findById(1L)).thenReturn(enabledDept());
        when(doctorAccountApplicationService.usernameExists("doctor_new")).thenReturn(true);

        BizException exception = assertThrows(BizException.class, () -> service.create(command));

        assertEquals(409, exception.getCode());
        verify(doctorRepository, never()).save(any(Doctor.class));
    }

    @Test
    @DisplayName("新增医生同时创建账号与档案")
    void create_success() {
        DoctorCreateCommand command = validCreateCommand();
        when(deptRepository.findById(1L)).thenReturn(enabledDept());
        when(doctorAccountApplicationService.usernameExists("doctor_new")).thenReturn(false);
        when(doctorAccountApplicationService.createDoctorAccount(any())).thenReturn(20L);
        org.mockito.Mockito.doAnswer(invocation -> {
            Doctor doctor = invocation.getArgument(0);
            doctor.setId(30L);
            return null;
        }).when(doctorRepository).save(any(Doctor.class));

        Long id = service.create(command);

        assertEquals(30L, id);
        verify(doctorAccountApplicationService).createDoctorAccount(any());
        verify(doctorRepository).save(any(Doctor.class));
    }

    @Test
    @DisplayName("修改医生状态时同步更新登录账号状态")
    void update_syncAccountStatus() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        doctor.setUserId(2L);
        when(doctorRepository.findById(1L)).thenReturn(doctor);
        when(deptRepository.findById(1L)).thenReturn(enabledDept());

        DoctorUpdateCommand command = new DoctorUpdateCommand();
        command.setRealName("李医生");
        command.setDeptId(1L);
        command.setStatus(0);

        service.update(1L, command);

        ArgumentCaptor<DoctorAccountUpdateCommand> captor =
                ArgumentCaptor.forClass(DoctorAccountUpdateCommand.class);
        verify(doctorAccountApplicationService).updateDoctorAccount(eq(2L), captor.capture());
        assertEquals(0, captor.getValue().getStatus());
        verify(doctorRepository).save(doctor);
    }

    private DoctorCreateCommand validCreateCommand() {
        DoctorCreateCommand command = new DoctorCreateCommand();
        command.setUsername("doctor_new");
        command.setPassword("123456");
        command.setRealName("新医生");
        command.setDeptId(1L);
        command.setTitle("主治医师");
        return command;
    }

    private Dept enabledDept() {
        Dept dept = new Dept();
        dept.setId(1L);
        dept.setDeptName("内科");
        dept.setStatus(1);
        return dept;
    }
}
