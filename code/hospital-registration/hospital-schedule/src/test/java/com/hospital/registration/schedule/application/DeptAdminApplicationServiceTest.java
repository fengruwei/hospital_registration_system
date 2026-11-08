package com.hospital.registration.schedule.application;

import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.schedule.application.dto.DeptCommand;
import com.hospital.registration.schedule.domain.entity.Dept;
import com.hospital.registration.schedule.domain.repository.DeptRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 科室管理应用服务测试。
 */
@ExtendWith(MockitoExtension.class)
class DeptAdminApplicationServiceTest {

    @Mock
    private DeptRepository deptRepository;

    @InjectMocks
    private DeptAdminApplicationService service;

    @Test
    @DisplayName("新增科室时名称重复返回 409")
    void create_rejectDuplicateName() {
        DeptCommand command = new DeptCommand();
        command.setDeptName("内科");
        command.setDeptCode("INTERNAL");
        when(deptRepository.existsName("内科", null)).thenReturn(true);

        BizException exception = assertThrows(BizException.class, () -> service.create(command));

        assertEquals(409, exception.getCode());
        verify(deptRepository, never()).save(any(Dept.class));
    }

    @Test
    @DisplayName("科室存在在岗医生时禁止停用")
    void disable_rejectWhenActiveDoctorsExist() {
        Dept dept = new Dept();
        dept.setId(1L);
        dept.setStatus(1);
        when(deptRepository.findById(1L)).thenReturn(dept);
        when(deptRepository.countDoctorsByDeptAndStatus(1L, 1)).thenReturn(1L);

        BizException exception = assertThrows(BizException.class, () -> service.disable(1L));

        assertEquals(409, exception.getCode());
        verify(deptRepository, never()).save(any(Dept.class));
    }

    @Test
    @DisplayName("新增科室成功并返回主键")
    void create_success() {
        DeptCommand command = new DeptCommand();
        command.setDeptName("皮肤科");
        command.setDeptCode("dermatology");
        command.setDescription("皮肤科门诊");
        when(deptRepository.existsName("皮肤科", null)).thenReturn(false);
        when(deptRepository.existsCode("DERMATOLOGY", null)).thenReturn(false);
        org.mockito.Mockito.doAnswer(invocation -> {
            Dept dept = invocation.getArgument(0);
            dept.setId(10L);
            return null;
        }).when(deptRepository).save(any(Dept.class));

        Long id = service.create(command);

        assertEquals(10L, id);
        verify(deptRepository).save(any(Dept.class));
    }
}
