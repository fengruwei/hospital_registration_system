package com.hospital.registration.app.controller;

import com.hospital.registration.app.application.ScheduleStopApplicationService;
import com.hospital.registration.common.api.Result;
import com.hospital.registration.common.audit.AuditLog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 排班停诊接口。
 */
@Tag(name = "排班", description = "排班停诊处理")
@RestController
@RequestMapping("/api/schedule")
@RequiredArgsConstructor
public class ScheduleStopController {

    private final ScheduleStopApplicationService scheduleStopApplicationService;

    /**
     * 停诊处理。
     *
     * @param scheduleId 排班 ID
     * @return 操作结果
     */
    @Operation(summary = "停诊处理（管理员）")
    @AuditLog(module = "排班管理", action = "停诊处理")
    @PostMapping("/stop/{scheduleId}")
    public Result<Void> stop(@PathVariable Long scheduleId) {
        scheduleStopApplicationService.stop(scheduleId);
        return Result.success();
    }
}
