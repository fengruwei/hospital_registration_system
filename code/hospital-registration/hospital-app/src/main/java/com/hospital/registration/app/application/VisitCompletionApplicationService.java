package com.hospital.registration.app.application;

import com.hospital.registration.app.application.dto.CompleteVisitCommand;
import com.hospital.registration.registration.application.RegistrationApplicationService;
import com.hospital.registration.registration.domain.entity.Registration;
import com.hospital.registration.visit.application.VisitApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 就诊完成用例编排。
 */
@Service
@RequiredArgsConstructor
public class VisitCompletionApplicationService {

    private final RegistrationApplicationService registrationApplicationService;
    private final VisitApplicationService visitApplicationService;

    /**
     * 保存就诊记录并完成挂号单，不执行 FR-22 历史归档。
     *
     * @param command 完成就诊命令
     */
    @Transactional
    public void complete(CompleteVisitCommand command) {
        Registration registration = registrationApplicationService
                .requireForVisitCompletion(command.getRegistrationId());
        visitApplicationService.record(
                registration.getId(),
                registration.getUserId(),
                registration.getDoctorId(),
                command.getDiagnosis().trim(),
                command.getPrescription());
        registrationApplicationService.complete(registration.getId());
    }
}
