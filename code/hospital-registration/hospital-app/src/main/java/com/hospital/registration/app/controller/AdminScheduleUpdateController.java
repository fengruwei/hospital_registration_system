package com.hospital.registration.app.controller;

import com.hospital.registration.app.application.AdminScheduleUpdateApplicationService;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.audit.AuditLog;
import com.hospital.registration.schedule.application.dto.ScheduleUpdateCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员排班修改接口。
 */
@Tag(name = "管理员排班", description = "管理员修改排班")
@RestController
@RequestMapping("/api/admin/schedules")
@RequiredArgsConstructor
public class AdminScheduleUpdateController {

    private final AdminScheduleUpdateApplicationService adminScheduleUpdateApplicationService;

    /**
     * 修改排班。
     *
     * @param id 排班 ID
     * @param command 修改命令
     * @return 操作结果
     */
    @Operation(summary = "修改排班")
    @AuditLog(module = "排班管理", action = "修改排班")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id,
                               @Valid @RequestBody ScheduleUpdateCommand command) {
        adminScheduleUpdateApplicationService.update(id, command);
        return Result.success();
    }
}
