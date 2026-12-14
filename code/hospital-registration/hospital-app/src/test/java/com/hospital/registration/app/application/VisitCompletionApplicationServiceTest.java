package com.hospital.registration.app.application;

import com.hospital.registration.app.application.dto.CompleteVisitCommand;
import com.hospital.registration.registration.application.RegistrationApplicationService;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.visit.application.VisitApplicationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 就诊记录保存编排测试。
 */
@ExtendWith(MockitoExtension.class)
class VisitCompletionApplicationServiceTest {

    @Mock
    private RegistrationApplicationService registrationApplicationService;

    @Mock
    private VisitApplicationService visitApplicationService;

    @InjectMocks
    private VisitCompletionApplicationService service;

    @Test
    @DisplayName("完成就诊时先保存记录再完成挂号单")
    void complete_recordsVisitAndCompletesRegistration() {
        Registration registration = new Registration();
        registration.setId(10L);
        registration.setUserId(4L);
        registration.setDoctorId(1L);
        when(registrationApplicationService.requireForVisitCompletion(10L))
                .thenReturn(registration);

        CompleteVisitCommand command = new CompleteVisitCommand();
        command.setRegistrationId(10L);
        command.setDiagnosis("感冒");
        command.setPrescription("多休息");

        service.complete(command);

        verify(visitApplicationService).record(10L, 4L, 1L, "感冒", "多休息");
        verify(registrationApplicationService).complete(10L);
    }
}
