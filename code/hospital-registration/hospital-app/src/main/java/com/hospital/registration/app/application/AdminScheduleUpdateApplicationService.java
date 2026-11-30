package com.hospital.registration.app.application;

import com.hospital.registration.auth.domain.model.CurrentUser;
import com.hospital.registration.auth.domain.repository.CurrentUserProvider;
import com.hospital.registration.common.exception.BizException;
import com.hospital.registration.registration.application.RegistrationApplicationService;
import com.hospital.registration.schedule.application.ScheduleApplicationService;
import com.hospital.registration.schedule.application.dto.ScheduleUpdateCommand;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理员修改排班用例编排。
 */
@Service
@RequiredArgsConstructor
public class AdminScheduleUpdateApplicationService {

    private final ScheduleApplicationService scheduleApplicationService;
    private final RegistrationApplicationService registrationApplicationService;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 修改排班并根据有效挂号情况执行安全约束。
     *
     * @param scheduleId 排班 ID
     * @param command 修改命令
     */
    @Transactional
    public void update(Long scheduleId, ScheduleUpdateCommand command) {
        CurrentUser currentUser = currentUserProvider.currentUser();
        if (currentUser == null || !currentUser.hasRole("ADMIN")) {
            throw BizException.of(403, "仅管理员可修改排班");
        }
        boolean hasBlockingRegistrations =
                registrationApplicationService.hasBlockingRegistration(scheduleId);
        scheduleApplicationService.update(scheduleId, command, hasBlockingRegistrations);
    }
}
